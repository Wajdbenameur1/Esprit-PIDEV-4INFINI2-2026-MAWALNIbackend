package tn.esprit.backendmawalni.dto;

import java.util.List;

public class PackFormResponseDTO {

    private List<FieldDTO> fields;
    private List<String> documents;

    public List<FieldDTO> getFields() { return fields; }
    public void setFields(List<FieldDTO> fields) { this.fields = fields; }

    public List<String> getDocuments() { return documents; }
    public void setDocuments(List<String> documents) { this.documents = documents; }

    public static class FieldDTO {
        private String fieldKey;
        private String label;
        private String fieldType;
        private Boolean required;

        public String getFieldKey() { return fieldKey; }
        public void setFieldKey(String fieldKey) { this.fieldKey = fieldKey; }

        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }

        public String getFieldType() { return fieldType; }
        public void setFieldType(String fieldType) { this.fieldType = fieldType; }

        public Boolean getRequired() { return required; }
        public void setRequired(Boolean required) { this.required = required; }
    }
}
