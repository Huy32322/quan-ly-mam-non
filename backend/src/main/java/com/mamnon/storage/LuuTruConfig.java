package com.mamnon.storage;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;
import java.time.Clock;

/**
 * Chọn nơi lưu ảnh: có đủ CLOUDINARY_* => Cloudinary, không thì thư mục cục bộ.
 * Lưu cục bộ thì đăng ký thêm /uploads/** để trình duyệt tải ảnh về.
 */
@Configuration
@EnableConfigurationProperties(UploadProperties.class)
public class LuuTruConfig implements WebMvcConfigurer {

    private final UploadProperties props;
    private final ObjectProvider<LuuTruAnh> luuTruAnh;

    public LuuTruConfig(UploadProperties props, ObjectProvider<LuuTruAnh> luuTruAnh) {
        this.props = props;
        this.luuTruAnh = luuTruAnh;
    }

    @Bean
    public LuuTruAnh luuTruAnh() {
        if (props.cloudinary() != null && props.cloudinary().daCauHinh()) {
            return new CloudinaryLuuTruAnh(props.cloudinary(), RestClient.builder(), Clock.systemUTC());
        }
        return new LocalLuuTruAnh(Path.of(props.thuMuc() == null ? "uploads" : props.thuMuc()));
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (luuTruAnh.getIfAvailable() instanceof LocalLuuTruAnh local) {
            registry.addResourceHandler("/uploads/**")
                    .addResourceLocations(local.getGoc().toUri().toString());
        }
    }
}
