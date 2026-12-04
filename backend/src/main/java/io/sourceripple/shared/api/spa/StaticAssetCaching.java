package io.sourceripple.shared.api.spa;

import java.time.Duration;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Vite puts a content hash in every file name under {@code /assets}, so those files never change and can be
 * cached for a year. {@code index.html} is served by the default handler and stays uncached, so a new deploy
 * is picked up on the next page load.
 */
@Configuration(proxyBeanMethods = false)
public class StaticAssetCaching implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/assets/**")
                .addResourceLocations("classpath:/static/assets/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }
}
