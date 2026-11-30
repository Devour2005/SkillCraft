package com.skillcraft.notification.event;

public final class KafkaTopics {

	public static final String USER_REGISTERED = "user.registered";
	public static final String ENROLLMENT_CREATED = "enrollment.created";
	public static final String PAYMENT_PROCESSED = "payment.processed";
	public static final String STUDENT_PAYMENT_SUBMITTED = "student.payment.submitted";

	private KafkaTopics() {
	}
}
