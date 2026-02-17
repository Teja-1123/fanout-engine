package com.fanout.transformation;

import com.fanout.model.Record;

public class XmlTransformer implements Transformer {

    @Override
    public String transform(Record record) {
        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<record id=\"").append(record.getId()).append("\">\n");
        record.getFields().forEach((key, value) ->
            xml.append("  <").append(key).append(">")
               .append(escapeXml(value))
               .append("</").append(key).append(">\n")
        );
        xml.append("</record>");
        return xml.toString();
    }

    private String escapeXml(String value) {
        return value.replace("&", "&amp;")
                    .replace("<", "&lt;")
                    .replace(">", "&gt;")
                    .replace("\"", "&quot;");
    }

    @Override
    public String getSinkName() { return "MESSAGE-QUEUE"; }
}