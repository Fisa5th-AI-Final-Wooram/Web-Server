package com.example.demo;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
	"spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver",
	"spring.datasource.url=jdbc:mysql://[아이피]:3306/[테이블명]?useSSL=false&useUnicode=true&serverTimezone=Asia/Seoul",
	"spring.datasource.username=[아이디]",
	"spring.datasource.password=[비밀번호]",
	"spring.jpa.hibernate.ddl-auto=none",
	"spring.jpa.show-sql=false"
})
class DemoApplicationTests {

	@Test
	void contextLoads() {
	}

}
