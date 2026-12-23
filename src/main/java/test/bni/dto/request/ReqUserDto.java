package test.bni.dto.request;

import lombok.AllArgsConstructor;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class ReqUserDto {
    private String name;
    private String username;
    private String email;
    private String role;
}
