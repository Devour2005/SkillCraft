package com.skillcraft.gateway.service;

import com.skillcraft.gateway.domain.GatewayUser;
import com.skillcraft.gateway.domain.UserRole;
import com.skillcraft.gateway.dto.AdminCourseView;
import com.skillcraft.gateway.dto.AdminUpdateCourseRequest;
import com.skillcraft.gateway.dto.AdminUpdateUserRequest;
import com.skillcraft.gateway.dto.AdminUserView;
import com.skillcraft.gateway.dto.TeacherCourseStudentsView;
import com.skillcraft.gateway.repository.GatewayUserRepository;
import com.skillcraft.gateway.security.JwtService;
import com.skillcraft.util.collection_utils.ListsUtil;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Typed calls into management on behalf of the currently logged-in admin
 * session. A fresh, short-lived JWT is minted per call from the session's
 * principal rather than stored, so the web UI never needs to manage tokens.
 */
@Service
@RequiredArgsConstructor
public class ManagementApiClient {

	private final RestClient managementRestClient;
	private final GatewayUserRepository userRepository;
	private final JwtService jwtService;
	private final ManagementCaller caller;

	public List<AdminUserView> getUsersByRoles(Authentication authentication, List<UserRole> roles) {
		Object[] roleNames = ListsUtil.map(roles, Enum::name).toArray();
		return caller.idempotent(() -> managementRestClient.get()
				.uri(uriBuilder -> uriBuilder.path("/api/users").queryParam("role", roleNames).build())
				.header(HttpHeaders.AUTHORIZATION, bearer(authentication))
				.retrieve()
				.body(new ParameterizedTypeReference<List<AdminUserView>>() {}));
	}

	public AdminUserView getUser(Authentication authentication, Long id) {
		return caller.idempotent(() -> managementRestClient.get()
				.uri("/api/users/{id}", id)
				.header(HttpHeaders.AUTHORIZATION, bearer(authentication))
				.retrieve()
				.body(AdminUserView.class));
	}

	public AdminUserView updateUser(Authentication authentication, Long id, AdminUpdateUserRequest request) {
		return caller.safe(() -> managementRestClient.put()
				.uri("/api/users/{id}", id)
				.header(HttpHeaders.AUTHORIZATION, bearer(authentication))
				.body(request)
				.retrieve()
				.body(AdminUserView.class));
	}

	public void deactivateUser(Authentication authentication, Long id) {
		caller.safeRun(() -> managementRestClient.post()
				.uri("/api/users/{id}/deactivate", id)
				.header(HttpHeaders.AUTHORIZATION, bearer(authentication))
				.retrieve()
				.toBodilessEntity());
	}

	public void deleteUser(Authentication authentication, Long id) {
		caller.safeRun(() -> managementRestClient.delete()
				.uri("/api/users/{id}", id)
				.header(HttpHeaders.AUTHORIZATION, bearer(authentication))
				.retrieve()
				.toBodilessEntity());
	}

	public List<AdminCourseView> getAllCourses(Authentication authentication) {
		return caller.idempotent(() -> managementRestClient.get()
				.uri("/api/courses/all")
				.header(HttpHeaders.AUTHORIZATION, bearer(authentication))
				.retrieve()
				.body(new ParameterizedTypeReference<List<AdminCourseView>>() {}));
	}

	public AdminCourseView getCourse(Authentication authentication, Long id) {
		return caller.idempotent(() -> managementRestClient.get()
				.uri("/api/courses/{id}", id)
				.header(HttpHeaders.AUTHORIZATION, bearer(authentication))
				.retrieve()
				.body(AdminCourseView.class));
	}

	public AdminCourseView updateCourse(Authentication authentication, Long id, AdminUpdateCourseRequest request) {
		return caller.safe(() -> managementRestClient.put()
				.uri("/api/courses/{id}", id)
				.header(HttpHeaders.AUTHORIZATION, bearer(authentication))
				.body(request)
				.retrieve()
				.body(AdminCourseView.class));
	}

	public List<AdminCourseView> getMyCourses(Authentication teacher) {
		return caller.idempotent(() -> managementRestClient.get()
				.uri("/api/teachers/me/courses")
				.header(HttpHeaders.AUTHORIZATION, bearer(teacher))
				.retrieve()
				.body(new ParameterizedTypeReference<List<AdminCourseView>>() {}));
	}

	public TeacherCourseStudentsView getMyCourseStudents(Authentication teacher, Long courseId) {
		return caller.idempotent(() -> managementRestClient.get()
				.uri("/api/teachers/me/courses/{id}/students", courseId)
				.header(HttpHeaders.AUTHORIZATION, bearer(teacher))
				.retrieve()
				.body(TeacherCourseStudentsView.class));
	}

	/** Records a completed tuition payment; management itself requires the caller to be an ACCOUNTANT. */
	public void recordTuitionPayment(Authentication accountant, Long studentUserId, BigDecimal amount, String comment) {
		caller.safeRun(() -> managementRestClient.post()
				.uri("/api/payments")
				.header(HttpHeaders.AUTHORIZATION, bearer(accountant))
				.body(Map.of("targetUserId", studentUserId, "amount", amount, "type", "STUDENT_TUITION", "comment", comment))
				.retrieve()
				.toBodilessEntity());
	}

	private String bearer(Authentication authentication) {
		GatewayUser user = userRepository.findByEmailIgnoreCase(authentication.getName())
				.orElseThrow(() -> new IllegalStateException("Authenticated user vanished: " + authentication.getName()));
		return "Bearer " + jwtService.issueToken(user);
	}
}
