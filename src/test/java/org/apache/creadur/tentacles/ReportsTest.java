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

import java.net.URI;

import org.junit.Test;

public class ReportsTest {

    private static final String SUFFIX = ".licenses.html";
    private static final String LONG_DIRECTORY = "directory/".repeat(30);

    @Test
    public void shortNamesAreOnlyFlattened() {
        assertThat(Reports.fileName(URI.create("org/apache/rat/rat-0.11.jar"), SUFFIX))
                .isEqualTo("org.apache.rat.rat-0.11.jar.licenses.html");
    }

    @Test
    public void nameWithMaximumLengthIsNotShortened() {
        final String name = "a".repeat(Reports.MAX_FILE_NAME_LENGTH - SUFFIX.length());

        assertThat(Reports.fileName(URI.create(name), SUFFIX)).isEqualTo(name + SUFFIX);
        assertThat(Reports.fileName(URI.create(name + "a"), SUFFIX))
                .hasSize(Reports.MAX_FILE_NAME_LENGTH)
                .isNotEqualTo(name + "a" + SUFFIX);
    }

    @Test
    public void longNamesAreShortenedAndKeepTheArtifactName() {
        final URI uri = URI.create(LONG_DIRECTORY + "rat-0.11.jar");

        assertThat(Reports.fileName(uri, SUFFIX))
                .hasSize(Reports.MAX_FILE_NAME_LENGTH)
                .doesNotContain("/")
                .endsWith(".rat-0.11.jar" + SUFFIX)
                .isEqualTo(Reports.fileName(uri, SUFFIX));
    }

    @Test
    public void longNamesWithTheSameEndingStayUnique() {
        final URI first = URI.create("first/" + LONG_DIRECTORY + "rat-0.11.jar");
        final URI second = URI.create("second/" + LONG_DIRECTORY + "rat-0.11.jar");

        assertThat(Reports.fileName(first, SUFFIX))
                .isNotEqualTo(Reports.fileName(second, SUFFIX));
    }
}
