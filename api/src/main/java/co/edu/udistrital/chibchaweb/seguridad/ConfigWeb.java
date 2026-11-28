package co.edu.udistrital.chibchaweb.seguridad;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Registra el control de acceso para la API; las páginas estáticas (.html, .css, .js) quedan libres. */
@Configuration
public class ConfigWeb implements WebMvcConfigurer {

    private final SeguridadInterceptor seguridad;

    public ConfigWeb(SeguridadInterceptor seguridad) {
        this.seguridad = seguridad;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(seguridad)
                .addPathPatterns("/**")
                .excludePathPatterns("/", "/*.html", "/*.css", "/*.js", "/*.ico", "/error");
    }
}
