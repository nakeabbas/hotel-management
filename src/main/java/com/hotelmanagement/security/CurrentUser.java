package com.hotelmanagement.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

/**
 * Resolves the authenticated {@link AppUser} for a controller method parameter.
 * <p>
 * Prefer {@code @AuthenticationPrincipal(expression = "username") String email} in controllers and
 * look the user up in the service: that keeps a disabled account from working until its token
 * expires. This annotation is for handlers that genuinely need the entity.
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@AuthenticationPrincipal(expression = "@appUserDetailsService.loadAppUser(#this.username)")
public @interface CurrentUser {
}
