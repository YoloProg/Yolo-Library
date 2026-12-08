package yolo_lib.http;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.apache.http.HttpEntity;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.apache.http.util.EntityUtils;

import yolo_lib.YoloLib;

/**
 * Небольшая обёртка над вложенным Apache HttpClient 4.5.x.
 * Другие моды (например, httpgoodoldmod) могут брать общий клиент через {@link #client()}
 * или создавать свой через {@link #newClient(int, int)}.
 */
public final class YoloHttp {
	private static final String USER_AGENT = "yolo-lib/1.0 (Minecraft mod)";
	private static final int DEFAULT_TIMEOUT_MS = 10_000;

	private static volatile CloseableHttpClient shared;

	private YoloHttp() {
	}

	/** Общий клиент с пулом соединений. Закрывать его вызывающему коду НЕ нужно. */
	public static CloseableHttpClient client() {
		CloseableHttpClient c = shared;
		if (c == null) {
			synchronized (YoloHttp.class) {
				c = shared;
				if (c == null) {
					c = newClient(DEFAULT_TIMEOUT_MS, DEFAULT_TIMEOUT_MS);
					shared = c;
					Runtime.getRuntime().addShutdownHook(new Thread(YoloHttp::shutdown, "yolo-lib-http-shutdown"));
				}
			}
		}
		return c;
	}

	/** Новый независимый клиент. Его закрывает тот, кто его создал. */
	public static CloseableHttpClient newClient(int connectTimeoutMs, int socketTimeoutMs) {
		PoolingHttpClientConnectionManager cm = new PoolingHttpClientConnectionManager();
		cm.setMaxTotal(20);
		cm.setDefaultMaxPerRoute(10);

		RequestConfig config = RequestConfig.custom()
				.setConnectTimeout(connectTimeoutMs)
				.setConnectionRequestTimeout(connectTimeoutMs)
				.setSocketTimeout(socketTimeoutMs)
				.build();

		return HttpClients.custom()
				.setConnectionManager(cm)
				.setDefaultRequestConfig(config)
				.setUserAgent(USER_AGENT)
				.useSystemProperties()
				.build();
	}

	/** Простой GET: возвращает тело ответа как UTF-8 строку, при коде не 2xx бросает IOException. */
	public static String get(String url) throws IOException {
		try (CloseableHttpResponse response = client().execute(new HttpGet(url))) {
			int code = response.getStatusLine().getStatusCode();
			HttpEntity entity = response.getEntity();
			String body = entity == null ? "" : EntityUtils.toString(entity, StandardCharsets.UTF_8);
			if (code < 200 || code >= 300) {
				throw new IOException("HTTP " + code + " for " + url);
			}
			return body;
		}
	}

	/** Закрывает общий клиент. Вызывается автоматически при выходе из JVM. */
	public static void shutdown() {
		CloseableHttpClient c;
		synchronized (YoloHttp.class) {
			c = shared;
			shared = null;
		}
		if (c != null) {
			try {
				c.close();
			} catch (IOException e) {
				YoloLib.LOGGER.warn("Failed to close shared HttpClient", e);
			}
		}
	}

	/**
	 * Проверяет, что все три вложенные библиотеки реально загружены, и пишет их версии в лог.
	 *
	 * @return true, если всё на месте
	 */
	public static boolean verifyLibraries() {
		String[][] checks = {
				{"httpclient", "org.apache.http.impl.client.HttpClients"},
				{"httpcore", "org.apache.http.HttpEntity"},
				{"commons-logging", "org.apache.commons.logging.LogFactory"},
		};
		boolean ok = true;
		for (String[] check : checks) {
			try {
				Class<?> cls = Class.forName(check[1], false, YoloHttp.class.getClassLoader());
				String version = cls.getPackage() != null ? cls.getPackage().getImplementationVersion() : null;
				YoloLib.LOGGER.info("Bundled {} OK (version {})", check[0], version != null ? version : "unknown");
			} catch (ClassNotFoundException | LinkageError e) {
				ok = false;
				YoloLib.LOGGER.error("Bundled library '{}' is NOT available: class {} could not be loaded", check[0], check[1], e);
			}
		}
		return ok;
	}
}
