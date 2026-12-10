package com.mamnon.dto.thanhtoan;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TuChoiRequest(
        @NotBlank(message = "Vui lòng nhập lý do từ chối") @Size(max = 200, message = "Lý do tối đa 200 ký tự")
        String lyDo) {
}
