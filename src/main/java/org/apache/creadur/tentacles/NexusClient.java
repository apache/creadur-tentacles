/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.apache.creadur.tentacles;

import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.classic.methods.HttpHead;
import org.apache.hc.client5.http.classic.methods.HttpUriRequest;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.HttpHeaders;
import org.apache.hc.core5.http.HttpStatus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.codehaus.swizzle.stream.StreamLexer;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.util.LinkedHashSet;
import java.util.Set;

public class NexusClient {

    private static final Logger log = LogManager.getLogger(NexusClient.class);
    private static final String SLASH = "/";
    private static final String ONE_UP = "../";
    private static final String USER_AGENT_CONTENTS = "Mozilla/5.0 (X11; U; Linux x86_64; en-US; rv:1.9.2.13) Gecko/20101206 Ubuntu/10.10 (maverick) Firefox/3.6.13";

    private final CloseableHttpClient client;
    private final FileSystem fileSystem;
    private final IOSystem ioSystem;
    private final int retries;

    public NexusClient(final Platform platform) {

        System.setProperty("http.keepAlive", "false");
        System.setProperty("http.maxConnections", "50");

        this.retries = Integer.parseInt(System.getProperty("NexusClient.retries", "5"));

        this.client = HttpClientBuilder.create().disableContentCompression()
                .build();
        this.fileSystem = platform.fileSystem();
        this.ioSystem = platform.ioSystem();
    }

    /**
     * Checks whether the given URI can be loaded, the reason is logged if this is not the case.
     *
     * @param uri URI of the repository.
     * @return {@code true} if the repository exists and is reachable.
     */
    public boolean exists(final URI uri) {
        try (ClassicHttpResponse response = get(uri)) {
            return isSuccessful(uri, response);
        } catch (final IOException e) {
            log.error("Unable to reach {}", uri, e);
            return false;
        }
    }

    private static boolean isSuccessful(final URI uri, final ClassicHttpResponse response) {
        final int status = response.getCode();
        if (status == HttpStatus.SC_OK) {
            return true;
        }
        if (status == HttpStatus.SC_NOT_FOUND) {
            log.error("Not found: {} (HTTP status {})", uri, status);
        } else {
            log.error("Unable to load {} (HTTP status {})", uri, status);
        }
        return false;
    }

    public File download(final URI uri, final File file) throws IOException {
        final long length = getContentLength(uri);

        if (file.exists()) {
            if (file.length() == length) {
                log.info("Skipping download as file exists already: {}", uri);
                return file;
            } else {
                log.info("Incomplete - Continue downloading {} ({} bytes)", uri, length);
            }
        } else {
            log.info("Downloading {} bytes from {}", length, uri);
        }

        try (ClassicHttpResponse response = get(uri); InputStream content = response.getEntity().getContent()) {
            this.fileSystem.mkparent(file);
            this.ioSystem.copy(content, file);
        }

        return file;
    }

    private Long getContentLength(final URI uri) throws IOException {
        try (final ClassicHttpResponse head = head(uri)) {
            final Header[] headers = head.getHeaders(HttpHeaders.CONTENT_LENGTH);

            if (headers != null && headers.length >= 1) {
                return Long.valueOf(headers[0].getValue());
            }

            return (long) -1;
        }
    }

    private ClassicHttpResponse get(final URI uri) throws IOException {
        return get(new HttpGet(uri), this.retries);
    }

    private ClassicHttpResponse head(final URI uri) throws IOException {
        return get(new HttpHead(uri), this.retries);
    }

    private ClassicHttpResponse get(final HttpUriRequest request, int tries) throws IOException {
        try {
            request.setHeader(HttpHeaders.USER_AGENT, USER_AGENT_CONTENTS);
            return this.client.execute(request);
        } catch (final IOException e) {
            if (tries > 0) {
                try {
                    Thread.sleep(250);
                } catch (final InterruptedException ie) {
                    Thread.interrupted();
                    throw new IOException("Interrupted", ie);
                }
                return get(request, tries - 1);
            } else {
                throw e;
            }
        }
    }

    public Set<URI> crawl(final URI index) throws IOException {
        log.info("Crawl {}", index);
        final Set<URI> resources = new LinkedHashSet<>();

        try (final ClassicHttpResponse response = get(index);
             final InputStream content = response.getEntity().getContent()) {

            if (!isSuccessful(index, response)) {
                return resources;
            }

            final StreamLexer lexer = new StreamLexer(content);
            final Set<URI> crawl = new LinkedHashSet<>();

            // <a
            // href="https://repository.apache.org/content/repositories/orgapacheopenejb-094/archetype-catalog.xml">archetype-catalog.xml</a>
            while (lexer.readAndMark("<a ", "/a>")) {
                try {
                    final String link = lexer.peek("href=\"", "\"");
                    final String name = lexer.peek(">", "<");

                    final URI uri = index.resolve(link);

                    if (name.equals(ONE_UP)) {
                        continue;
                    }
                    if (link.equals(ONE_UP)) {
                        continue;
                    }

                    if (name.endsWith(SLASH)) {
                        crawl.add(uri);
                        continue;
                    }

                    resources.add(uri);

                } finally {
                    lexer.unmark();
                }
            }

            for (final URI uri : crawl) {
                resources.addAll(crawl(uri));
            }

            return resources;
        }
    }
}