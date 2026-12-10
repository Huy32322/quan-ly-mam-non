package com.mamnon.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

/** Một trang kết quả (không trả thẳng Page của Spring ra JSON vì cấu trúc của nó không ổn định). */
public record TrangDto<T>(List<T> items, long tongSo, int trang, int kichThuoc) {

    public static <E, T> TrangDto<T> tu(Page<E> page, Function<E, T> map) {
        return new TrangDto<>(page.getContent().stream().map(map).toList(),
                page.getTotalElements(), page.getNumber(), page.getSize());
    }

    public static <E, T> TrangDto<T> tu(Page<E> page, List<T> items) {
        return new TrangDto<>(items, page.getTotalElements(), page.getNumber(), page.getSize());
    }
}
