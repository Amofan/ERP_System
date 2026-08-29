package com.example.erp.common.json;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;

import java.io.IOException;

public class NonNegativeIntegerDeserializer extends JsonDeserializer<Integer> {
    public static final String MESSAGE = "BOM 明细排序号必须为非负整数";

    @Override
    public Integer deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
            try {
                return parser.getIntValue();
            } catch (RuntimeException exception) {
                throw InvalidFormatException.from(parser, MESSAGE, parser.getNumberValue(), Integer.class);
            }
        }
        if (parser.hasToken(JsonToken.VALUE_STRING)) {
            String value = parser.getText().trim();
            try {
                return Integer.valueOf(value);
            } catch (NumberFormatException exception) {
                throw InvalidFormatException.from(parser, MESSAGE, value, Integer.class);
            }
        }
        if (parser.hasToken(JsonToken.VALUE_NULL)) return null;
        throw InvalidFormatException.from(parser, MESSAGE, parser.getText(), Integer.class);
    }
}
