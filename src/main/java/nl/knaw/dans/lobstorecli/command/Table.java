/*
 * Copyright (C) 2026 DANS - Data Archiving and Networked Services (info@dans.knaw.nl)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nl.knaw.dans.lobstorecli.command;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Prints rows as a table with aligned columns: a header, a line of dashes, and the rows, with two spaces between the columns. Empty values are
 * printed as <code>-</code>, so that the output can also be split on whitespace.
 */
final class Table {
    private static final String EMPTY = "-";
    private static final String SEPARATOR = "  ";

    private final List<String> headers;
    private final List<List<String>> rows = new ArrayList<>();

    Table(String... headers) {
        this.headers = List.of(headers);
    }

    void addRow(String... values) {
        if (values.length != headers.size()) {
            throw new IllegalArgumentException("Expected " + headers.size() + " values, got " + values.length);
        }
        rows.add(Arrays.stream(values).map(value -> value == null || value.isBlank() ? EMPTY : value).toList());
    }

    void print(PrintStream out) {
        var widths = new int[headers.size()];
        for (var i = 0; i < headers.size(); i++) {
            widths[i] = headers.get(i).length();
            for (var row : rows) {
                widths[i] = Math.max(widths[i], row.get(i).length());
            }
        }
        out.println(line(headers, widths));
        out.println(line(Arrays.stream(widths).mapToObj("-"::repeat).toList(), widths));
        for (var row : rows) {
            out.println(line(row, widths));
        }
    }

    private static String line(List<String> values, int[] widths) {
        var cells = new ArrayList<String>();
        for (var i = 0; i < values.size(); i++) {
            // No padding after the last column
            cells.add(i == values.size() - 1 ? values.get(i) : String.format("%-" + widths[i] + "s", values.get(i)));
        }
        return cells.stream().collect(Collectors.joining(SEPARATOR));
    }
}
