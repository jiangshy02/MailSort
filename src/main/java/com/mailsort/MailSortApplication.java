package com.mailsort;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MailSortApplication {
    public static void main(String[] args) {
        SpringApplication.run(MailSortApplication.class, args);
    }
}
