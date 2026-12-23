package test.bni.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import test.bni.dto.request.ReqUserDto;
import test.bni.dto.response.ResCreateUserDto;
import test.bni.dto.response.ResUserDto;
import test.bni.exception.ApiClientException;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;

@Component
public class Bagian1Controller implements CommandLineRunner {

    private final RestClient restClientJsonPlaceholder;
    private final RestClient restClientBeeceptor;

    private final int MAX_RETRY = 3;
    private final int BACKOFF_MS = 1000;

    public Bagian1Controller(RestClient.Builder builder,
                             @Value("${baseurl-jsonplaceholder}") String baseUrlSuccess,
                             @Value("${baseurl-beeceptor}") String baseUrlFailed) {

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();

        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(httpClient);
        factory.setReadTimeout(Duration.ofSeconds(5));

        this.restClientJsonPlaceholder = builder.clone()
                .baseUrl(baseUrlSuccess)
                .requestFactory(factory)
                .build();
        this.restClientBeeceptor = builder.clone()
                .baseUrl(baseUrlFailed)
                .requestFactory(factory)
                .build();
    }


    @Override
    public void run(String... args) {
        System.out.println("Bagian 1, Soal 1:");
        runSafely("Success", this::getUsersSuccess);
        runSafely("Not found", this::getUsersNotFound);
        runSafely("Internal Server Error", this::getUsersInternalServerError);
        runSafely("Delay 6s", this::getUsersDelay6S);

        System.out.println("\n=====================");
        System.out.println("Bagian 1, Soal 2:");
        runSafely("Create new user", this::createUser);

    }

    private void executeWithRetry(Runnable action){
        int retryCount = 0;

        while (true){
            try{
                try{
                    action.run();
                    return;
                } catch (ResourceAccessException exception){
                    throw new ApiClientException("Timeout (connect 3s, read 5s)", 0);
                }
            }
            catch (ApiClientException exception){
                Boolean canRetry = exception.getStatusCode() == 0 || exception.getStatusCode()>= 500;
                if (Boolean.FALSE.equals(canRetry)){
                    System.out.printf("Status %d tidak di-retry%n", exception.getStatusCode());
                    throw exception;
                }

                if (retryCount >= MAX_RETRY){
                    System.out.printf("Retry sudah habis%n");
                    throw exception;
                }

                retryCount += 1;
                System.out.printf("Gagal dengan status %d. Retry %d/%d. Backoff %dms%n", exception.getStatusCode(), retryCount, MAX_RETRY, BACKOFF_MS);

                try{
                    Thread.sleep(BACKOFF_MS);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    private void runSafely(String title, Runnable action){
        System.out.println("===" + title + "===");
        try{
            executeWithRetry(action);
        } catch (ApiClientException exception){
            System.out.printf("Terjadi error: '%s' dengan status code: %d%n", exception.getMessage(), exception.getStatusCode());
        }
        System.out.println();
    }

    private void getUsersSuccess(){
        ResponseEntity<List<ResUserDto>> response = restClientJsonPlaceholder.get()
                .uri("/users")
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .toEntity(new ParameterizedTypeReference<List<ResUserDto>>() {});

        System.out.println("HTTP Status Code: " + response.getStatusCode());

        List<ResUserDto> users = response.getBody();
        if (users.isEmpty()) {
            System.out.println("Body kosong");
            return;
        }

        System.out.println("Email berakhiran .biz:");

        List<ResUserDto> filteredUser = users.stream()
                .filter(u -> u.getEmail() != null && u.getEmail().toLowerCase().endsWith(".biz") )
                .toList();

        if (filteredUser.isEmpty()) System.out.println("User dengan email berakhiran .biz tidak ditemukan");
        filteredUser.forEach(u ->
                System.out.printf("[%d] %s - %s%n", u.getId(), u.getName(), u.getEmail()));
    }

    private void getUsersNotFound() throws ApiClientException{
        restClientJsonPlaceholder.get()
                .uri("/users/9999")
                .accept(MediaType.APPLICATION_JSON)
                .retrieve()
                .onStatus(status -> status.isSameCodeAs(HttpStatus.NOT_FOUND), (req, res) -> {
                    throw new ApiClientException(res.getStatusText(), res.getStatusCode().value());
                })
                .toEntity(new ParameterizedTypeReference<List<ResUserDto>>() {});

    }

    private void getUsersInternalServerError() throws ApiClientException{
        restClientBeeceptor.get()
                .uri("/users/500")
            .accept(MediaType.APPLICATION_JSON)
            .retrieve()
            .onStatus(status -> status.isSameCodeAs(HttpStatus.INTERNAL_SERVER_ERROR), (req, res) -> {
                throw new ApiClientException(res.getStatusText(), res.getStatusCode().value());
            })
            .toEntity(new ParameterizedTypeReference<List<ResUserDto>>() {});

    }

    private void getUsersDelay6S() throws ApiClientException{
        long startTime = System.nanoTime();
        try{
            restClientBeeceptor.get()
                    .uri("/delay6s")
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
                        throw new ApiClientException(res.getStatusText(), res.getStatusCode().value());
                    })
                    .toEntity(new ParameterizedTypeReference<List<ResUserDto>>() {});
        }
        finally {
            long endTime = System.nanoTime();
            double duration = (endTime - startTime) / 1_000_000_000.0;

            System.out.printf("Durasi request: %.3f detik%n", duration);
        }

    }

    private void createUser(){
        ReqUserDto userDto = new ReqUserDto(
                "Budi Santoso",
                "budisantoso",
                "budi.santoso@example.com",
                "BACKEND_ENGINEER"
        );

        ResponseEntity<ResCreateUserDto> response = restClientJsonPlaceholder.post()
                .uri("/users")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(userDto)
                .retrieve()
                .onStatus(HttpStatusCode::isError, (req, res) -> {
                    throw new ApiClientException(res.getStatusText(), res.getStatusCode().value());
                })
                .toEntity(ResCreateUserDto.class);

        int statusCode = response.getStatusCode().value();
        System.out.println("HTTP Status Code: " + statusCode);

        if (statusCode != 200 && statusCode != 201) {
            throw new ApiClientException("Status code bukan 200/201", statusCode);
        }

        ResCreateUserDto resCreateUserDto = response.getBody();
        System.out.println("User berhasil dibuat dengan ID: " + resCreateUserDto.getId());
    }
}
