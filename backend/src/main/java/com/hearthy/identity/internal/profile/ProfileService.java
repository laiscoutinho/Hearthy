package com.hearthy.identity.internal.profile;

import com.hearthy.identity.internal.IdentityRepository;
import com.hearthy.identity.internal.IdentityRepository.AvatarRow;
import com.hearthy.platform.ApiException;
import java.io.IOException;
import java.time.Clock;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Nome, fundo e foto de perfil da conta. Tudo fica salvo e vale em qualquer aparelho. */
@Service
public class ProfileService {

	/** Fundos que a tela inicial oferece. PRAIA é o padrão de contas novas. */
	public static final Set<String> BACKGROUNDS = Set.of("PRAIA", "CASA", "FLORESTA");
	public static final long MAX_AVATAR_BYTES = 2L * 1024 * 1024;

	private final IdentityRepository repository;
	private final Clock clock;

	public ProfileService(IdentityRepository repository, Clock clock) {
		this.repository = repository;
		this.clock = clock;
	}

	public void rename(UUID userId, String rawName) {
		String name = rawName == null ? "" : rawName.strip();
		if (name.length() < 2 || name.length() > 60) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "O nome precisa ter de 2 a 60 caracteres.");
		}
		repository.updateDisplayName(userId, name, clock.instant());
	}

	public void chooseBackground(UUID userId, String key) {
		if (!BACKGROUNDS.contains(key)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Escolha um dos fundos disponíveis.");
		}
		repository.updateBackground(userId, key, clock.instant());
	}

	/** Aceita JPEG, PNG ou WebP até 2 MB. O tipo vem dos primeiros bytes, não do nome nem do cabeçalho enviado. */
	public void saveAvatar(UUID userId, MultipartFile file) throws IOException {
		if (file == null || file.isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Escolha uma imagem.");
		}
		if (file.getSize() > MAX_AVATAR_BYTES) {
			throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "AVATAR_TOO_LARGE", "A imagem pode ter até 2 MB.");
		}
		byte[] data = file.getBytes();
		String type = detectType(data);
		if (type == null) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "AVATAR_INVALID", "Envie uma imagem JPEG, PNG ou WebP.");
		}
		repository.upsertAvatar(userId, type, data, clock.instant());
	}

	public Optional<AvatarRow> avatar(UUID userId) {
		return repository.findAvatar(userId);
	}

	public void removeAvatar(UUID userId) {
		repository.deleteAvatar(userId);
	}

	static String detectType(byte[] data) {
		if (data.length >= 3 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF) {
			return "image/jpeg";
		}
		if (data.length >= 8 && (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G') {
			return "image/png";
		}
		if (data.length >= 12 && data[0] == 'R' && data[1] == 'I' && data[2] == 'F' && data[3] == 'F'
				&& data[8] == 'W' && data[9] == 'E' && data[10] == 'B' && data[11] == 'P') {
			return "image/webp";
		}
		return null;
	}
}
