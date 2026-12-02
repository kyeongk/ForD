package com.forD.security;

import com.forD.domain.MemberVO;
import com.forD.mapper.MemberMapper;
import com.forD.security.domain.CustomUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import lombok.Setter;
import lombok.extern.log4j.Log4j2;

@Log4j2
@Service
public class CustomUserDetailsService implements UserDetailsService{
	@Setter(onMethod_= {@Autowired})
	private MemberMapper memberMapper;
	
	@Override
	public UserDetails loadUserByUsername(String userName) throws UsernameNotFoundException{
		log.warn("Load User By UserName: "+userName);
		//userName means userid
		MemberVO vo=memberMapper.read(userName);
		if(vo==null) {
			throw new UsernameNotFoundException(userName);
		}
		return new CustomUser(vo);
	}

}
