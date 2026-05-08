package batch.controller;


import batch.service.FileService;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;


@Component
@Slf4j
public class Batch {

    private final Lock lock = new ReentrantLock();
    @Autowired
    FileService fileService;

    @Scheduled(cron = "0 * * * * *")
    public void renderingPhoto() throws IOException, URISyntaxException {
        if (lock.tryLock()) {
            try {
                fileService.renderingImg();
            } finally {
                lock.unlock();
            }
        } else {
            log.info("renderingPhoto working ...");
        }
    }

}
