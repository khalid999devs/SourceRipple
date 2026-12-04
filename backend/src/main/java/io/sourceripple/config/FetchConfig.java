package io.sourceripple.config;

import io.sourceripple.service.fetch.AddressPolicy;
import io.sourceripple.service.fetch.GlobalFetchLimits;
import io.sourceripple.service.fetch.GuardedDns;
import io.sourceripple.service.fetch.OkHttpWebFetcher;
import io.sourceripple.service.fetch.RemoteAddressInterceptor;
import io.sourceripple.service.fetch.RobotsPolicyService;
import io.sourceripple.service.fetch.SafeFetchProxy;
import io.sourceripple.service.fetch.UrlCanonicalizer;
import io.sourceripple.service.fetch.WebFetcher;
import io.sourceripple.service.fetch.WebhookTransport;
import okhttp3.Dns;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class FetchConfig {

    static final String REPOSITORY_URL = "https://github.com/khalid999devs/SourceRipple";

    @Bean
    AddressPolicy addressPolicy(SourceRippleProperties properties) {
        return new AddressPolicy(properties.fetch().allowPrivateTargets());
    }

    @Bean
    UrlCanonicalizer urlCanonicalizer(GlobalFetchLimits limits, AddressPolicy addressPolicy) {
        return new UrlCanonicalizer(limits.allowedPorts(), addressPolicy);
    }

    @Bean
    WebFetcher webFetcher(
            GlobalFetchLimits limits,
            AddressPolicy addressPolicy,
            UrlCanonicalizer canonicalizer,
            RobotsPolicyService robots,
            ObjectProvider<BuildProperties> buildProperties) {
        OkHttpWebFetcher http = new OkHttpWebFetcher(
                limits,
                new GuardedDns(addressPolicy, Dns.SYSTEM),
                new RemoteAddressInterceptor(addressPolicy),
                userAgent(buildProperties.getIfAvailable()));
        return new SafeFetchProxy(http, canonicalizer, robots, limits);
    }

    @Bean
    WebhookTransport webhookTransport(
            GlobalFetchLimits limits,
            AddressPolicy addressPolicy,
            UrlCanonicalizer canonicalizer,
            ObjectProvider<BuildProperties> buildProperties) {
        OkHttpWebFetcher http = new OkHttpWebFetcher(
                limits,
                new GuardedDns(addressPolicy, Dns.SYSTEM),
                new RemoteAddressInterceptor(addressPolicy),
                userAgent(buildProperties.getIfAvailable()));
        return (url, headers, body, timeout) -> http.post(canonicalizer.canonicalize(url).value(), headers, body, timeout);
    }

    static String userAgent(BuildProperties build) {
        String version = build == null ? "dev" : build.getVersion();
        return "SourceRippleBot/" + version + " (+" + REPOSITORY_URL + ")";
    }
}
