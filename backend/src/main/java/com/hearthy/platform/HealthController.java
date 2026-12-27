package com.hearthy.platform;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/v1")
class HealthController {

	record Health(String status) {
	}

	@GetMapping("/health")
	Health health() {
		return new Health("UP");
	}
}
