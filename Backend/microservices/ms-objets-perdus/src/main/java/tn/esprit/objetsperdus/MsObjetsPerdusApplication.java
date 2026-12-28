package tn.esprit.objetsperdus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class MsObjetsPerdusApplication {

	public static void main(String[] args) {
		SpringApplication.run(MsObjetsPerdusApplication.class, args);
	}

}
