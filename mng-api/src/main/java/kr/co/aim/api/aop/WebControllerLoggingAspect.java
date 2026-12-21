package kr.co.aim.api.aop;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.slf4j.MDC;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;

@Aspect
@Component
@RequiredArgsConstructor
@Profile("web")
@Slf4j
public class WebControllerLoggingAspect {

    private final ObjectMapper objectMapper;

    @Pointcut("execution(* kr.co.aim.api.web.controller..*(..))")
    public void webControllerPointcut() {
    }

    @Around("webControllerPointcut()")
    public Object logController(ProceedingJoinPoint joinPoint) throws Throwable {
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        String methodName = joinPoint.getSignature().getDeclaringType().getSimpleName()
                + "." + joinPoint.getSignature().getName();
        String httpInfo = extractHttpInfo();
        String argsJson = serializeArgs(joinPoint.getArgs());

        log.info(">>> [CTRL START] {} | {} | args={}", httpInfo, methodName, argsJson);

        try {
            Object result = joinPoint.proceed();
            stopWatch.stop();
            log.info("<<< [CTRL END]   {} | {} | status=OK | elapsed={}ms | txId={}",
                    httpInfo, methodName, stopWatch.getTotalTimeMillis(), MDC.get("transactionId"));
            return result;
        } catch (Throwable e) {
            stopWatch.stop();
            log.error("<<< [CTRL FAIL]  {} | {} | status=ERROR | elapsed={}ms | txId={} | reason={}",
                    httpInfo, methodName, stopWatch.getTotalTimeMillis(), MDC.get("transactionId"), e.getMessage());
            throw e;
        }
    }

    private String extractHttpInfo() {
        ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            return "HTTP N/A";
        }
        HttpServletRequest req = attrs.getRequest();
        String query = req.getQueryString();
        if (query != null && !query.isEmpty()) {
            return req.getMethod() + " " + req.getRequestURI() + "?" + query;
        }
        return req.getMethod() + " " + req.getRequestURI();
    }

    private String serializeArgs(Object[] args) {
        if (args == null || args.length == 0) {
            return "[]";
        }
        List<Object> printable = new ArrayList<>();
        for (Object arg : args) {
            if (arg instanceof HttpServletRequest || arg instanceof HttpServletResponse || arg instanceof Pageable) {
                if (arg instanceof Pageable pageable) {
                    printable.add("Pageable(page=" + pageable.getPageNumber() + ", size=" + pageable.getPageSize() + ")");
                }
                continue;
            }
            printable.add(arg);
        }
        try {
            return objectMapper.writeValueAsString(printable);
        } catch (Exception e) {
            return printable.toString();
        }
    }
}