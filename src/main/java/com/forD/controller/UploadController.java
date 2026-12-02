package com.forD.controller;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import com.forD.config.UploadStorage;
import com.forD.domain.AttachFileDTO;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;

import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import net.coobird.thumbnailator.Thumbnailator;

@Controller
@Log4j2
@AllArgsConstructor
public class UploadController {
	private UploadStorage storage;

	//날짜 폴더 생성
	private String getFolder() {
		SimpleDateFormat sdf=new SimpleDateFormat("yyyy-MM-dd");
		Date date=new Date();
		String str=sdf.format(date);
		return str.replace("-", File.separator);
	}

	//이미지 타입인지 체크
	private boolean checkImageType(File file) {
		try {
			String contentType=Files.probeContentType(file.toPath());
			return contentType!=null&&contentType.startsWith("image");
		}catch(IOException e) {
			log.error(e.getMessage());
		}
		return false;
	}

	//Ajax로 파일 업로드
	@PreAuthorize("hasRole('ROLE_ADMIN')")
	@PostMapping(value="/uploadAjaxAction", produces=MediaType.APPLICATION_JSON_VALUE)
	@ResponseBody
	public ResponseEntity<List<AttachFileDTO>> uploadAjaxPost(MultipartFile[] uploadFile) {
		List<AttachFileDTO> list=new ArrayList<>();

		String uploadFolderPath=getFolder();
		//make folder-----
		File uploadPath=storage.resolve(uploadFolderPath).toFile();

		if(uploadPath.exists()==false) {
			uploadPath.mkdirs();
		}
		//make yyyy/MM/dd folder

		for(MultipartFile multipartFile : uploadFile) {
			AttachFileDTO attachDTO=new AttachFileDTO();
			String uploadFileName=multipartFile.getOriginalFilename();

			//IE has file path
			uploadFileName=uploadFileName.substring(Math.max(uploadFileName.lastIndexOf("\\"),uploadFileName.lastIndexOf("/"))+1);
			attachDTO.setFileName(uploadFileName);

			UUID uuid=UUID.randomUUID();
			uploadFileName=uuid.toString()+"_"+uploadFileName;

			try {
				File saveFile=storage.resolve(uploadFolderPath, uploadFileName).toFile();
				multipartFile.transferTo(saveFile);

				attachDTO.setUuid(uuid.toString());
				attachDTO.setUploadPath(uploadFolderPath);
				//check image type file
				if(checkImageType(saveFile)) {
					attachDTO.setImage(true);
					//transferTo 이후에는 임시 파일이 사라지므로 저장된 파일에서 읽는다
					try(InputStream in=Files.newInputStream(saveFile.toPath());
							FileOutputStream thumbnail=new FileOutputStream(new File(uploadPath,"s_"+uploadFileName))){
						Thumbnailator.createThumbnail(in,thumbnail, 250,360);
					}
				}
				//add to List
				list.add(attachDTO);
			}catch(Exception e) {
				log.error("파일 업로드 실패: "+e.getMessage());
			}//end catch
		}//end for
		return new ResponseEntity<>(list,HttpStatus.OK);
	}

	//업로드한 파일 보여주기
	@GetMapping("/display")
	@ResponseBody
	public ResponseEntity<byte[]> getFile(String fileName){
		try {
			File file=storage.resolve(fileName).toFile();
			if(file.isFile()==false) {
				return new ResponseEntity<>(HttpStatus.NOT_FOUND);
			}
			HttpHeaders header=new HttpHeaders();
			String contentType=Files.probeContentType(file.toPath());
			if(contentType!=null) {
				header.add("Content-Type", contentType);
			}
			return new ResponseEntity<>(FileCopyUtils.copyToByteArray(file),header,HttpStatus.OK);
		}catch(IOException|RuntimeException e){
			//업로드 폴더 밖의 경로이거나 읽을 수 없는 파일
			return new ResponseEntity<>(HttpStatus.NOT_FOUND);
		}
	}

	//첨부파일 다운로드
	@GetMapping(value="/download", produces=MediaType.APPLICATION_OCTET_STREAM_VALUE)
	@ResponseBody
	public ResponseEntity<Resource> downloadFile(@RequestHeader("User-Agent") String userAgent, String fileName){
		Resource resource;
		try {
			resource=new FileSystemResource(storage.resolve(fileName));
		}catch(RuntimeException e) {
			return new ResponseEntity<>(HttpStatus.NOT_FOUND);
		}

		if(resource.exists()==false) {
			return new ResponseEntity<>(HttpStatus.NOT_FOUND);
		}

		String resourceName=resource.getFilename();

		//remove UUID
		String resourceOriginalName=resourceName.substring(resourceName.indexOf("_")+1);

		HttpHeaders headers=new HttpHeaders();
		try {
			String downloadName=null;
			if(userAgent.contains("Trident")) {
				downloadName=URLEncoder.encode(resourceOriginalName, "UTF-8").replaceAll("\\+", " ");
			}else if(userAgent.contains("Edge")) {
				downloadName=URLEncoder.encode(resourceOriginalName, "UTF-8");
			}else {
				downloadName=new String(resourceOriginalName.getBytes("UTF-8"), "ISO-8859-1");
			}
			headers.add("Content-Disposition", "attachment; filename="+downloadName);
		}catch(UnsupportedEncodingException e) {
			log.error(e.getMessage());
		}
		return new ResponseEntity<Resource>(resource, headers, HttpStatus.OK);
	}

	//일반 파일만 삭제 (폴더나 링크는 건드리지 않음)
	private void deleteRegularFile(Path path) throws IOException {
		if(Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS)) {
			Files.delete(path);
		}
	}

	//서버에서 첨부파일 삭제
	@PreAuthorize("hasRole('ROLE_ADMIN')")
	@PostMapping("/deleteFile")
	@ResponseBody
	public ResponseEntity<String> deleteFile(String fileName, String type){
		try {
			Path target=storage.resolve(URLDecoder.decode(fileName, "UTF-8"));
			if("image".equals(type)) {
				//썸네일(s_파일명)과 같은 폴더의 원본을 함께 삭제. 경로 전체가 아니라 파일명에서만 s_ 를 뗀다
				String name=target.getFileName().toString();
				if(name.startsWith("s_")==false) {
					return new ResponseEntity<>(HttpStatus.NOT_FOUND);
				}
				String originalName=name.substring(2);
				if(originalName.isEmpty()||originalName.equals(".")||originalName.equals("..")) {
					return new ResponseEntity<>(HttpStatus.NOT_FOUND);
				}
				Path original=target.resolveSibling(originalName).normalize();
				if(original.startsWith(storage.getRoot())==false) {
					return new ResponseEntity<>(HttpStatus.NOT_FOUND);
				}
				deleteRegularFile(target);
				deleteRegularFile(original);
			}else {
				deleteRegularFile(target);
			}
		}catch(IOException|RuntimeException e) {
			return new ResponseEntity<>(HttpStatus.NOT_FOUND);
		}
		return new ResponseEntity<String>("delete",HttpStatus.OK);
	}
}
