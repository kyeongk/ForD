package com.forD.config;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

//업로드 폴더 위치를 설정(ford.upload-dir)에서 읽고, 그 폴더 밖으로 나가는 경로를 막는다
@Component
public class UploadStorage {

	private final Path root;

	public UploadStorage(@Value("${ford.upload-dir}") String uploadDir) {
		this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
	}

	public Path getRoot() {
		return root;
	}

	//업로드 폴더 기준 상대경로를 실제 경로로 변환. "../" 등으로 폴더를 벗어나면 예외
	//역슬래시(\)도 어느 운영체제에서든 폴더 구분자로 본다. Windows 에서 저장한 경로를 Linux 에서도 읽을 수 있고,
	//"..\\..\\" 같은 경로가 Linux 에서 평범한 파일 이름으로 취급돼 검사를 지나치는 일도 없다
	public Path resolve(String first, String... more) {
		Path path = root.resolve(Paths.get(first, more).toString().replace('\\', '/')).normalize();
		if (!path.startsWith(root)) {
			throw new IllegalArgumentException("업로드 폴더 밖의 경로입니다.");
		}
		return path;
	}
}
