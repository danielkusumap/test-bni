package test.bni.dto.response;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ResAddressDto {
    private String street;
    private String suite;
    private String city;
    private String zipcode;
    private ResGeoDto geo;
}
