package uz.taskmanager.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("dev") // faqat "dev" profilida ishlaydi, productionda emas
public class BrowserLauncher {

    @Value("${server.port:8080}")
    private int port;

    // Ilova to'liq tayyor bo'lgandan keyin bir marta chaqiriladi
    @EventListener(ApplicationReadyEvent.class)
    public void openBrowser() {
        String url = "http://localhost:" + port;
        try {
            new ProcessBuilder("xdg-open", url).start(); // Linux; Windows'da: "cmd", "/c", "start", url
            log.info("Brauzer ochildi: {}", url);
        } catch (Exception e) {
            log.warn("Brauzerni ochib bo'lmadi, qo'lda oching: {}", url);
        }
    }
}