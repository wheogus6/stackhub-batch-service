package batch.service;


import com.fasterxml.jackson.databind.ObjectMapper;
import batch.dto.FileDto;
import batch.dto.MemberDto;
import batch.dto.MessageDto;
import batch.dto.SmsDto;
import batch.repository.MemberPhotoRepository;
import batch.repository.MemberRepositoryCustom;
import batch.repository.SettingRepositoryCustom;
import batch.utill.EncryptionUtil;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.codec.binary.Base64;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import com.jcraft.jsch.*;
import java.util.Properties;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import javax.management.openmbean.InvalidKeyException;
import java.io.*;
import java.net.URI;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class FileService {

    @Autowired
    MemberPhotoRepository memberPhotoRepository;
    @Autowired
    MemberRepositoryCustom memberRepositoryCustom;
    @Autowired
    SettingRepositoryCustom settingRepositoryCustom;

    @Autowired
    MemberService memberService;


    @Value("${ftp.server.url}")
    private String ftpServer;

    @Value("${ftp.port}")
    private int ftpPort;

    @Value("${ftp.user}")
    private String ftpUser;

    @Value("${ftp.pwd}")
    private String ftpPwd;

    @Value("${ftp.folder}")
    private String ftpFolder;

    @Value("${ftp.return.url}")
    private String ftpReturnUrl;

    @Value("${back.ftp.server.url}")
    private String backupFtpServer;



    //TODO : 에펙 처리
    public void renderingImg() {
        log.info("Rendering photo task started");

        String mmsTime = settingRepositoryCustom.getMMSTime();

        int time = Integer.parseInt(mmsTime);

        log.info("time ==>>>>>>>>>>>>" + time);

        List<MemberDto> list = memberRepositoryCustom.findUploadMember();

        log.info("list size ======> " + list.size());

        if (list.size() > 0) {
            memberService.updateRenderSttus(list);
        }

        if (list.size() > 0) {
            renderVideo(list, time);
        }
        log.info("Rendering photo task end");
    }




    @Transactional
    public void renderVideo(List<MemberDto> list, int mmsTime) {

        LocalDateTime now = LocalDateTime.now();
        LocalDate localDate = now.toLocalDate();
        String yearMonthDay = localDate.toString();

        JSch jsch = new JSch();
        Session session = null;
        ChannelSftp channelSftp = null;

        try {
            session = jsch.getSession(ftpUser, ftpServer, ftpPort);
            session.setPassword(ftpPwd);
            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "no");
            session.setConfig(config);
            session.connect();
            channelSftp = (ChannelSftp) session.openChannel("sftp");
            channelSftp.connect();

            for (MemberDto dto : list) {
                String memorialCode = dto.getMemorialCode();
                List<FileDto> fileList = memberRepositoryCustom.findRenderPhoto(memorialCode);
                String ftpName = "";
                String filePath = "";

                for (FileDto fileDto : fileList) {
                    String fileDir = fileDto.getFileDir();
                    String fileId = fileDto.getFileId();

                    URI uri = new URI(fileDir);
                    String[] pathSegments = uri.getPath().split("/");
                    ftpName = pathSegments[1];
                    filePath = uri.getPath().substring(ftpName.length() + 2);

                    String saveFilePath = "C:\\Users\\render\\Desktop\\sample01\\(Footage)\\photo\\" + fileId + ".jpg";


                    try (FileOutputStream fileOutputStream = new FileOutputStream(saveFilePath)) {
                        channelSftp.get(ftpFolder + filePath, fileOutputStream);
                    } catch (Exception e) {
                        log.info("file download failed = " + filePath + "---->" + e);
                    }
                }

                String renderCheck = afterEffect();
                if (renderCheck.equals("00")) {
                    String renderPath = "C:\\Users\\render\\Desktop\\video\\render.mp4";


                    String fileName = yearMonthDay + "-" + memorialCode + ".mp4";

                    String directory = filePath.substring(0, filePath.lastIndexOf('/'));
                    String savePath = directory + "/" + fileName;

                    File localFile = new File(renderPath);

                    try (InputStream inputStream = new FileInputStream(localFile)) {
                        channelSftp.put(inputStream, ftpFolder + savePath);
                        submitBackupVideo(inputStream, savePath);
                    }

                    String videoUrl = ftpReturnUrl + savePath;

                    String memorialHallPath = "https://petcine.com/gday/front/memorialHall?funeral=" + memorialCode;
                    dto.setFuneralUrl(memorialHallPath);
                    dto.setVideoUrl(videoUrl);
                    //추모관이 만들어진 날짜
                    dto.setExpDate(now);
                    dto.setLimitDate(180);
                    memberService.updateViedo(dto);

                    /** sms 발송 */
//                    sendCompleteMms(dto, mmsTime, now, memorialHallPath);
                } else {
                    log.info("afterEffect error ==> " + dto.getUcode());
                    memberService.afterEffectErr(dto);
                }
            }
        } catch (Exception e) {
        }
    }

    private void sendCompleteMms(MemberDto dto, int mmsTime, LocalDateTime now, String memorialHallPath) {
        try {
            String serviceId = "ncp:sms:kr:283583576582:gday";
            String aKey = "HBXcD9sC2aOdNGuyp1qg";
            String sKey = "Cozu9tuSHN9P7qCjMlwCFp3D4QCEoKxfhKTYxIcd";
            String url = "https://sens.apigw.ntruss.com/sms/v2/services/" + serviceId + "/messages";

            long time = System.currentTimeMillis();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-ncp-apigw-timestamp", String.valueOf(time));
            headers.set("x-ncp-iam-access-key", aKey);
            headers.set("x-ncp-apigw-signature-v2", makeSignature(serviceId, aKey, sKey, time));


            String mobileNo = EncryptionUtil.decryption(dto.getMobileNo());
            String smsContents = "안녕하세요, "+ dto.getUname() +"님.\n\n" + dto.getPetName() + "의 소중한 기억을 계속해서 간직하실 수 있도록 저희 모바일 추모장을 안내드립니다.\n" + "모바일 추모장에서는 추모 글을 남기며, 가족 및 친구들과 함께 공유할 수 있습니다.\n\n모바일 추모장 링크주소:\n\n" + memorialHallPath + "\n\n" + dto.getPtName();

            MessageDto messageDto = new MessageDto();
            messageDto.setTo(mobileNo);
            messageDto.setContent(smsContents);
            List<MessageDto> memberDtoList = new ArrayList<>();
            memberDtoList.add(messageDto);


            LocalDateTime reserveTime = now.plusHours(mmsTime);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
            String formattedReserveTime = reserveTime.format(formatter);

            SmsDto request = SmsDto.builder()
                    .reserveTime(formattedReserveTime)
                    .type("LMS")
                    .contentType("COMM")
                    .countryCode("82")
                    .from("0327103599")
                    .content(messageDto.getContent())
                    .messages(memberDtoList)
                    .build();

            ObjectMapper objectMapper = new ObjectMapper();
            String body = objectMapper.writeValueAsString(request);
            HttpEntity<String> httpBody = new HttpEntity<>(body, headers);
            RestTemplate restTemplate = new RestTemplate();
            restTemplate.postForEntity(url, httpBody, String.class);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    //비디오 파일 백업
    public void submitBackupVideo(InputStream inputStream, String savePath){
        JSch jsch = new JSch();
        Session session = null;
        ChannelSftp channelSftp = null;
        try {
            session = jsch.getSession(ftpUser, backupFtpServer, ftpPort);
            session.setPassword(ftpPwd);
            Properties config = new Properties();
            config.put("StrictHostKeyChecking", "no");
            session.setConfig(config);
            session.connect();
            channelSftp = (ChannelSftp) session.openChannel("sftp");
            channelSftp.connect();

            channelSftp.put(inputStream, ftpFolder + savePath);

        } catch (Exception e) {

        }
    }



    public String makeSignature(String serviceId, String aKey, String sKey, Long time) throws NoSuchAlgorithmException, UnsupportedEncodingException, InvalidKeyException, java.security.InvalidKeyException {
        String space = " ";
        String newLine = "\n";
        String method = "POST";
        String url = "/sms/v2/services/"+ serviceId +"/messages";
        String timestamp = time.toString();
        String accessKey = aKey;
        String secretKey = sKey;

        String message = new StringBuilder()
                .append(method)
                .append(space)
                .append(url)
                .append(newLine)
                .append(timestamp)
                .append(newLine)
                .append(accessKey)
                .toString();

        SecretKeySpec signingKey = new SecretKeySpec(secretKey.getBytes("UTF-8"), "HmacSHA256");
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(signingKey);

        byte[] rawHmac = mac.doFinal(message.getBytes("UTF-8"));
        String encodeBase64String = Base64.encodeBase64String(rawHmac);

        return encodeBase64String;
    }


    //TODO 에펙 렌더 코드
    public String afterEffect() {
        long startTime = System.currentTimeMillis();
        String directory = "C:\\Program Files\\Adobe\\Adobe After Effects CS6\\Support Files";


        String command = "aerender -project C:\\Users\\render\\Desktop\\sample01\\sample01.aep -comp \"render\" -OMtemplate \"H.264\" -output C:\\Users\\render\\Desktop\\video\\render.mp4";

        ProcessBuilder processBuilder = new ProcessBuilder();
        processBuilder.directory(new File(directory));
        processBuilder.command("cmd.exe", "/c", command);
        processBuilder.redirectErrorStream(true);

        try {
            Process process = processBuilder.start();

            BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
            String line;

            while ((line = reader.readLine()) != null) {
                log.info("line = " + line);
            }

            process.waitFor();

            long endTime = System.currentTimeMillis();
            long elapsedTime = endTime - startTime;
            log.info("total renderingTIme(ms): " + elapsedTime);
            return "00";

        } catch (Exception e) {
            log.info("e: " + e);
            return "99";
        }
    }



}
