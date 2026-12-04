package io.sourceripple.demo.infrastructure;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "sourceripple.demo.enabled", havingValue = "true")
public class DemoConfig {}
