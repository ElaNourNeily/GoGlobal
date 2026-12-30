package com.skillforge.ms5.config;
import feign.Request;
import org.springframework.context.annotation.*;
import java.util.concurrent.TimeUnit;
@Configuration public class FeignConfig {
  @Bean Request.Options feignOptions(){return new Request.Options(1500,TimeUnit.MILLISECONDS,2500,TimeUnit.MILLISECONDS,true);}
}
