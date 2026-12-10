package com.mamnon.dto.admin;

import jakarta.validation.constraints.NotNull;

/** Khóa (false) / mở khóa (true) tài khoản. */
public record TrangThaiRequest(@NotNull(message = "Thiếu trạng thái") Boolean hoatDong) {
}
