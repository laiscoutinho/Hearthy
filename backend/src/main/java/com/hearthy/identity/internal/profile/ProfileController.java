package com.hearthy.identity.internal.profile;

import com.hearthy.identity.api.Authenticated;
import com.hearthy.identity.api.AuthenticatedUser;
import com.hearthy.identity.internal.IdentityRepository.AvatarRow;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.time.Duration;
import java.util.Optional;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequestMapping("/v1/me")
class ProfileController {

	record NameInput(@NotBlank @Size(max = 120) String displayName) {
	}

	record BackgroundInput(@NotBlank @Pattern(regexp = "PRAIA|CASA|FLORESTA") String backgroundKey) {
	}

	private final ProfileService profile;

	ProfileController(ProfileService profile) {
		this.profile = profile;
	}

	@PatchMapping
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void rename(@Authenticated AuthenticatedUser user, @Valid @RequestBody NameInput input) {
		profile.rename(user.id(), input.displayName());
	}

	@PutMapping("/background")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void background(@Authenticated AuthenticatedUser user, @Valid @RequestBody BackgroundInput input) {
		profile.chooseBackground(user.id(), input.backgroundKey());
	}

	@PutMapping(value = "/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void saveAvatar(@Authenticated AuthenticatedUser user, @RequestParam("file") MultipartFile file) throws IOException {
		profile.saveAvatar(user.id(), file);
	}

	/** A imagem muda de endereço a cada troca (?v=), então o cache privado pode durar um dia. */
	@GetMapping("/avatar")
	ResponseEntity<byte[]> avatar(@Authenticated AuthenticatedUser user) {
		Optional<AvatarRow> avatar = profile.avatar(user.id());
		if (avatar.isEmpty()) {
			return ResponseEntity.notFound().build();
		}
		return ResponseEntity.ok()
				.contentType(MediaType.parseMediaType(avatar.get().contentType()))
				.cacheControl(CacheControl.maxAge(Duration.ofDays(1)).cachePrivate())
				.body(avatar.get().data());
	}

	@DeleteMapping("/avatar")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void removeAvatar(@Authenticated AuthenticatedUser user) {
		profile.removeAvatar(user.id());
	}
}
