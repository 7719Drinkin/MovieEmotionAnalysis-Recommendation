package com.drinkindev.moviedataanalysis.common.web;

import com.drinkindev.moviedataanalysis.common.constant.HttpHeaderConstants;
import com.drinkindev.moviedataanalysis.common.util.TraceIdContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Slf4j
@Component
public class TraceIdFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String traceId = request.getHeader(HttpHeaderConstants.TRACE_ID);
        if (traceId == null || traceId.isBlank()) {
            traceId = TraceIdContext.generateTraceId();
        }

        TraceIdContext.setTraceId(traceId);
        response.setHeader(HttpHeaderConstants.TRACE_ID, traceId);

        try {
            filterChain.doFilter(request, response);
        } finally {
            TraceIdContext.clear();
        }
    }
}
