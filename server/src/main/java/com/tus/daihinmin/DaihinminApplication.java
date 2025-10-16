package com.tus.daihinmin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 大富豪アプリケーションのメインクラス
 * PRDで指定されたJava 21 + Spring Boot 3.xベースの実装
 */
@SpringBootApplication
public class DaihinminApplication {

    public static void main(String[] args) {
        SpringApplication.run(DaihinminApplication.class, args);
    }
}