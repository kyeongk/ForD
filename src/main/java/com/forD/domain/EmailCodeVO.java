package com.forD.domain;

import java.util.Date;

import lombok.Data;

//email_code_tbl 한 줄
@Data
public class EmailCodeVO {
	private String email;
	private String purpose;
	private String codeHash;
	private Date expiresAt;
	private int failures;
	private Date sentAt;
}
