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

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Runs Tentacles against a local repository, that links to its contents with another host name.
 */
public class MainIntegrationTest {

    private static final String REPOSITORY = "/content/repositories/staging/";
    private static final String ARCHIVE = "org/apache/rat/0.11/rat-0.11.jar";
    private static final String LICENSE = "Text of the license";
    private static final String NOTICE = "Text of the notice";

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private HttpServer server;

    @Before
    public void startRepository() throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        final String link = "<a href=\"http://127.0.0.1:" + port() + REPOSITORY + ARCHIVE + "\">rat-0.11.jar</a>";
        serve(REPOSITORY, link.getBytes(StandardCharsets.UTF_8));
        serve(REPOSITORY + ARCHIVE, archive());
        this.server.start();
    }

    @After
    public void stopRepository() {
        this.server.stop(0);
    }

    @Test
    public void reportsAreWrittenWithoutTheRepositoryUri() throws Exception {
        final Path output = this.folder.getRoot().toPath().resolve("output");

        Main.main(new String[] {"http://localhost:" + port() + REPOSITORY, output.toString()});

        assertThat(output.resolve("repo").resolve(ARCHIVE)).isRegularFile();
        assertThat(output.resolve("org.apache.rat.0.11.rat-0.11.jar.licenses.html"))
                .content().contains(LICENSE);
        assertThat(output.resolve("org.apache.rat.0.11.rat-0.11.jar.notices.html"))
                .content().contains(NOTICE);
        assertThat(output.resolve("archives.html")).content()
                .contains("href=\"org.apache.rat.0.11.rat-0.11.jar.licenses.html\"")
                .contains("href=\"org.apache.rat.0.11.rat-0.11.jar.notices.html\"");
    }

    @Test
    public void nothingIsCreatedIfTheRepositoryIsNotFound() throws Exception {
        assertThatNothingIsCreatedFor("http://localhost:" + port() + "/content/repositories/missing");
    }

    @Test
    public void nothingIsCreatedIfTheServerIsNotReachable() throws Exception {
        final String repository = "http://127.0.0.1:" + port() + REPOSITORY;
        this.server.stop(0);

        assertThatNothingIsCreatedFor(repository);
    }

    @Test
    public void nothingIsCreatedIfTheServerFails() throws Exception {
        this.server.createContext("/broken/", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(500, -1);
            }
        });

        assertThatNothingIsCreatedFor("http://localhost:" + port() + "/broken/");
    }

    @Test
    public void nothingIsCreatedIfTheLocalDirectoryDoesNotExist() throws Exception {
        assertThatNothingIsCreatedFor(this.folder.getRoot().toPath().resolve("missing").toUri().toString());
    }

    @Test
    public void missingSubdirectoriesAreSkipped() throws Exception {
        final Path output = this.folder.getRoot().toPath().resolve("output");
        final String links = "<a href=\"missing/\">missing/</a><a href=\"" + ARCHIVE + "\">rat-0.11.jar</a>";
        serve("/incomplete/" + ARCHIVE, archive());
        this.server.createContext("/incomplete/missing/", exchange -> {
            try (exchange) {
                exchange.sendResponseHeaders(404, 0);
            }
        });
        serve("/incomplete/", links.getBytes(StandardCharsets.UTF_8));

        Main.main(new String[] {"http://localhost:" + port() + "/incomplete/", output.toString()});

        assertThat(output.resolve("repo").resolve(ARCHIVE)).isRegularFile();
        assertThat(output.resolve("repo/missing")).doesNotExist();
    }

    @Test
    public void localRepositoriesAreScannedCompletelyByDefault() throws Exception {
        final Path output = scanLocalRepository();

        assertThat(output.resolve("repo/org/rat.jar")).isRegularFile();
        assertThat(output.resolve("repo/org/rat-sources.jar")).isRegularFile();
        assertThat(output.resolve("org.rat.jar.licenses.html")).content().contains(LICENSE);
    }

    @Test
    public void localRepositoriesCanBeFiltered() throws Exception {
        System.setProperty("filter", ".*-sources.*");
        try {
            final Path output = scanLocalRepository();

            assertThat(output.resolve("repo/org/rat.jar")).doesNotExist();
            assertThat(output.resolve("repo/org/rat-sources.jar")).isRegularFile();
        } finally {
            System.clearProperty("filter");
        }
    }

    private Path scanLocalRepository() throws Exception {
        final Path root = this.folder.getRoot().toPath();
        final Path directory = Files.createDirectories(root.resolve("local/org"));
        Files.write(directory.resolve("rat.jar"), archive());
        Files.write(directory.resolve("rat-sources.jar"), archive());
        final Path output = root.resolve("output");

        Main.main(new String[] {root.resolve("local").toUri().toString(), output.toString()});

        return output;
    }

    private void assertThatNothingIsCreatedFor(final String repository) throws Exception {
        final Path output = this.folder.getRoot().toPath().resolve("output");

        Main.main(new String[] {repository, output.toString()});

        assertThat(output).doesNotExist();
    }

    private int port() {
        return this.server.getAddress().getPort();
    }

    private void serve(final String path, final byte[] content) {
        this.server.createContext(path, exchange -> respond(exchange, content));
    }

    private static void respond(final HttpExchange exchange, final byte[] content) throws IOException {
        try (exchange) {
            if ("HEAD".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Content-Length", String.valueOf(content.length));
                exchange.sendResponseHeaders(200, -1);
            } else {
                exchange.sendResponseHeaders(200, content.length);
                exchange.getResponseBody().write(content);
            }
        }
    }

    private static byte[] archive() throws IOException {
        final ByteArrayOutputStream content = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(content)) {
            zip.putNextEntry(new ZipEntry("META-INF/LICENSE"));
            zip.write(LICENSE.getBytes(StandardCharsets.UTF_8));
            zip.putNextEntry(new ZipEntry("META-INF/NOTICE"));
            zip.write(NOTICE.getBytes(StandardCharsets.UTF_8));
        }
        return content.toByteArray();
    }
}
