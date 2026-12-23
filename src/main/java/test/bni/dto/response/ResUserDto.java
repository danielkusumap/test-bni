package test.bni.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResUserDto {
    private Integer id;
    private String name;
    private String username;
    private String email;
    private ResAddressDto address;
    private String phone;
    private String website;
}
