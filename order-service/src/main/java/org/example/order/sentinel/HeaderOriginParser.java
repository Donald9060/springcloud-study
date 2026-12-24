package org.example.order.sentinel;

import com.alibaba.csp.sentinel.adapter.spring.webmvc_v6x.callback.RequestOriginParser;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class HeaderOriginParser implements RequestOriginParser {
  @Override
  public String parseOrigin(HttpServletRequest request) {
    // 获取请求头
    String origin = request.getHeader("origin");
    // 非空判断
    if (!StringUtils.hasText(origin)) {
      origin = "blank";
    }
    return origin;
  }
}
