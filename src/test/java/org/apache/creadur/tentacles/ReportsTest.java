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

    private static final String LONG_DIRECTORY = "d".repeat(100);

    private final Reports reports = new Reports();

    @Test
    public void shortNamesAreOnlyFlattened() {
        assertThat(baseName("org/apache/rat/0.11/rat-0.11.jar"))
                .isEqualTo("org.apache.rat.0.11.rat-0.11.jar");
    }

    @Test
    public void onlyAsManyDirectoriesAsNecessaryAreAbbreviated() {
        assertThat(baseName("org/" + LONG_DIRECTORY + "/rat/0.11/rat-0.11.jar"))
                .isEqualTo("o.d.rat.0.11.rat-0.11.jar");
    }

    @Test
    public void tooLongArtifactNamesKeepTheirEnd() {
        assertThat(baseName("org/" + LONG_DIRECTORY + LONG_DIRECTORY + "-0.11.jar"))
                .hasSize(Reports.MAX_BASE_NAME_LENGTH)
                .endsWith("d-0.11.jar");
    }

    @Test
    public void namesAreUniqueAndStable() {
        assertThat(baseName("org/rat.jar")).isEqualTo("org.rat.jar");
        assertThat(baseName("org.rat.jar")).isEqualTo("org.rat.jar-2");
        assertThat(baseName("org/rat.jar")).isEqualTo("org.rat.jar");
    }

    @Test
    public void namesAreValidInLinks() {
        assertThat(baseName("org/my%20rat%2520.jar")).isEqualTo("org.my_rat_20.jar");
    }

    private String baseName(final String uri) {
        return this.reports.baseName(URI.create(uri));
    }
}
