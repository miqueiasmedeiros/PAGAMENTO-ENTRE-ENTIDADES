package com.payment.services;

import com.payment.domain.user.User;
import com.payment.dtos.NotificationDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;

@Service
@Slf4j
public class NotificationService {


    public final RestClient restClient;


    public NotificationService(RestClient.Builder builder, @Value("${external.notifier.url}") String notifierUrl) {
        this.restClient = builder
                .baseUrl(notifierUrl)
                .build();
    }

    public void sendNotification(String email, String message) throws Exception{

        NotificationDTO notificationRequest = new NotificationDTO(email, message);

        var response = restClient.post()
                .uri("/notify")
                .body(notificationRequest)
                .retrieve()
                .toBodilessEntity();

        if (!response.getStatusCode().is2xxSuccessful()){
            log.error("Erro ao enviar notificação");
            throw new Exception("Serviço de Notificação fora do ar");
        }
        log.info("Notificação enviada para: {} com sucesso!", email);
    }

//    @Autowired
//    private RestTemplate restTemplate;
//
//    public void sendNotification(User user, String message) throws Exception {
//        String email = user.getEmail();
//        NotificationDTO notificationRequest = new NotificationDTO(email, message);
//        System.out.println("Notificação enviada para: " + email + " com sucesso!");
////        ResponseEntity<String> notificationResponse = restTemplate.postForEntity("https://util.devi.tools/api/v1/notify",notificationRequest,  String.class);
////
////        if (!(notificationResponse.getStatusCode() == HttpStatus.OK)){
////            System.out.println("Erro ao enviar notificação");
////            throw new Exception("Serviço de notificação está fora do ar");
////
////        }
//    }
}
