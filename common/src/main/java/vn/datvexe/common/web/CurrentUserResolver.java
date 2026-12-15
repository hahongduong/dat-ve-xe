package vn.datvexe.common.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.MethodParameter;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/** Cho phep controller khai bao tham so CurrentUser. Kich hoat: @Import(CurrentUserResolver.class). */
public class CurrentUserResolver implements HandlerMethodArgumentResolver, WebMvcConfigurer {

    @Override
    public boolean supportsParameter(MethodParameter p) { return p.getParameterType() == CurrentUser.class; }

    @Override
    public Object resolveArgument(MethodParameter p, ModelAndViewContainer m, NativeWebRequest web, WebDataBinderFactory f) {
        HttpServletRequest r = web.getNativeRequest(HttpServletRequest.class);
        return CurrentUser.of(r.getHeader(Headers.USER_ID), r.getHeader(Headers.USER_EMAIL),
                r.getHeader(Headers.USER_ROLES), r.getHeader(Headers.OPERATOR_ID));
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) { resolvers.add(this); }
}
