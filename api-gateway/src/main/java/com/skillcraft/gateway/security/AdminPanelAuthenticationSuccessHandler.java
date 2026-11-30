package com.skillcraft.gateway.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

/**
 * Sends each role to the one page it may use after form login: ADMIN/MANAGER to
 * the admin panel, ACCOUNTANT to the payment notifications, TEACHER to their
 * courses, STUDENT to the pay page. A role with no page (none today) would get a
 * clear message on the login page rather than a raw 403 from the access check of
 * a page it was bounced into.
 */
@Component
public class AdminPanelAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

	@Override
	public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
			Authentication authentication) throws IOException, ServletException {
		Set<String> roles = Set.copyOf(authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.toList());

		//TODO: Refactor and add ACL or similar permission model
		String target;
		if (roles.contains("ROLE_ADMIN") || roles.contains("ROLE_MANAGER")) {
			target = "/admin";
		} else if (roles.contains("ROLE_ACCOUNTANT")) {
			target = "/accountant";
		} else if (roles.contains("ROLE_TEACHER")) {
			target = "/teacher";
		} else if (roles.contains("ROLE_STUDENT")) {
			target = "/pay";
		} else {
			SecurityContextHolder.clearContext();
			request.getSession().invalidate();
			response.sendRedirect(request.getContextPath() + "/login?denied");
			return;
		}

		response.sendRedirect(request.getContextPath() + target);
	}
}
