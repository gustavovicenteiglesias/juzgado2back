package com.bezkoder.spring.data.jpa.pagingsorting;

import java.util.TimeZone;

import jakarta.annotation.PostConstruct;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class SpringBootJpaPagingSortingApplication {
	 @PostConstruct
	    public void init(){
	      // Setting Spring Boot SetTimeZone
	      TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
	    }

	public static void main(String[] args) {
		SpringApplication.run(SpringBootJpaPagingSortingApplication.class, args);
	}

}
