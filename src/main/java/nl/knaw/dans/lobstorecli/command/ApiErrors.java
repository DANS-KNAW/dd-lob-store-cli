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

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import nl.knaw.dans.lobstorecli.client.ApiException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Prints the error responses of the service in a readable form.
 */
final class ApiErrors {
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private static final Map<String, String> LISTS = new LinkedHashMap<>();

    static {
        LISTS.put("sha1Sums", "Not in the LOB store");
        LISTS.put("transfersInProgress", "Transfer in progress");
        LISTS.put("alreadyErased", "Erased or being erased");
        LISTS.put("busyBuckets", "Bucket with an unfinished erase job");
    }

    private ApiErrors() {
    }

    /**
     * Prints the status, the message and, for an erase request that cannot be carried out, the files and buckets that are the cause, to stderr.
     */
    static void print(ApiException e) {
        var body = parse(e.getResponseBody());
        var message = body != null && body.hasNonNull("message") ? body.get("message").asText()
            : e.getResponseBody() != null && !e.getResponseBody().isBlank() ? e.getResponseBody() : e.getMessage();
        System.err.println("Error (status " + e.getCode() + "): " + message);
        if (body == null) {
            return;
        }
        for (var entry : LISTS.entrySet()) {
            var list = body.get(entry.getKey());
            if (list != null && list.isArray() && !list.isEmpty()) {
                var values = new ArrayList<String>();
                list.forEach(value -> values.add(value.asText()));
                System.err.println(entry.getValue() + ": " + String.join(", ", values));
            }
        }
    }

    static JsonNode parse(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            var node = MAPPER.readTree(body);
            return node.isObject() ? node : null;
        }
        catch (Exception e) {
            return null;
        }
    }
}
