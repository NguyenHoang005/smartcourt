package com.smartcourt.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class VenueCreateRequest {

    @NotBlank(message = "Tên cơ sở không được để trống")
    @Size(max = 100, message = "Tên cơ sở tối đa 100 ký tự")
    private String name;

    @NotBlank(message = "Thành phố không được để trống")
    @Size(max = 50, message = "Thành phố tối đa 50 ký tự")
    private String city;

    @NotBlank(message = "Quận/Huyện không được để trống")
    @Size(max = 50, message = "Quận/Huyện tối đa 50 ký tự")
    private String district;

    @NotBlank(message = "Địa chỉ không được để trống")
    @Size(max = 255, message = "Địa chỉ tối đa 255 ký tự")
    private String address;

    private String description;
}
