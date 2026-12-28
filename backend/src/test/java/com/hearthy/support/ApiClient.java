package com.hearthy.support;

import jakarta.servlet.http.Cookie;
import java.util.HashMap;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Cliente que se comporta como um navegador: guarda os cookies das respostas, reenvia em cada
 * requisição e copia o cookie de CSRF para o cabeçalho em métodos que mudam estado.
 */
public final class ApiClient {

	private static final String CSRF = "hearthy_csrf";

	private final MockMvc mvc;
	private final Map<String, String> cookies = new HashMap<>();

	public ApiClient(MockMvc mvc) {
		this.mvc = mvc;
	}

	public MvcResult get(String path) throws Exception {
		return perform(MockMvcRequestBuilders.get(path));
	}

	public MvcResult post(String path, String json) throws Exception {
		return perform(MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	public MvcResult put(String path, String json) throws Exception {
		return perform(MockMvcRequestBuilders.put(path).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	public MvcResult patch(String path, String json) throws Exception {
		return perform(MockMvcRequestBuilders.patch(path).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	/** Envia um arquivo como multipart no campo "file" (PUT), como o formulário de foto de perfil. */
	public MvcResult putFile(String path, String fileName, String contentType, byte[] bytes) throws Exception {
		MockMultipartFile file = new MockMultipartFile("file", fileName, contentType, bytes);
		return perform(MockMvcRequestBuilders.multipart(HttpMethod.PUT, path).file(file));
	}

	public MvcResult delete(String path) throws Exception {
		return perform(MockMvcRequestBuilders.delete(path));
	}

	public MvcResult postWithoutCsrf(String path, String json) throws Exception {
		return mvc.perform(MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(json)).andReturn();
	}

	public MvcResult postWithOrigin(String path, String json, String origin) throws Exception {
		MockHttpServletRequestBuilder request = MockMvcRequestBuilders.post(path).contentType(MediaType.APPLICATION_JSON).content(json)
				.header(HttpHeaders.ORIGIN, origin);
		return perform(request);
	}

	public String cookie(String name) {
		return cookies.get(name);
	}

	/** Define um cookie à mão, como um token antigo guardado em outro lugar. */
	public void setCookie(String name, String value) {
		cookies.put(name, value);
	}

	public boolean hasCookie(String name) {
		return cookies.containsKey(name);
	}

	private MvcResult perform(AbstractMockHttpServletRequestBuilder<?> request) throws Exception {
		cookies.forEach((name, value) -> request.cookie(new Cookie(name, value)));
		if (cookies.containsKey(CSRF)) {
			request.header("X-CSRF-Token", cookies.get(CSRF));
		}
		MvcResult result = mvc.perform(request).andReturn();
		for (String header : result.getResponse().getHeaders(HttpHeaders.SET_COOKIE)) {
			absorb(header);
		}
		return result;
	}

	private void absorb(String setCookie) {
		String pair = setCookie.split(";", 2)[0];
		int eq = pair.indexOf('=');
		String name = pair.substring(0, eq);
		String value = pair.substring(eq + 1);
		if (setCookie.contains("Max-Age=0")) {
			cookies.remove(name);
		} else {
			cookies.put(name, value);
		}
	}
}
