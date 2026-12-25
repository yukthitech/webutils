/*
 * The MIT License (MIT)
 * Copyright (c) 2015 "Yukthi Techsoft Pvt. Ltd." (http://yukthi-tech.co.in)

 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 * 
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 * 
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.webutils.common.form.model;

import java.lang.reflect.Field;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.webutils.common.form.annotations.LanguageType;
import com.webutils.common.form.otp.VerificationType;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Provides details about model field, that can be used by clients for dynamic ui
 * rendering and dynamic validations.
 * 
 * @author akiran
 */
@Data
@NoArgsConstructor
public class FieldDef
{
	/**
	 * Id of the field, in the cases where this field represents extension field.
	 */
	private String id;
	
	/**
	 * Name of the model.
	 */
	private String name;
	
	/**
	 * Label for user display.
	 */
	private String label;
	
	/**
	 * Description for user display.
	 */
	private String description;
	
	/**
	 * Data type of current field.
	 */
	private FieldType fieldType;
	
	/**
	 * Validations on this field.
	 */
	private List<ValidationDef> validations;

	/**
	 * In case of multi string value field, this will hold the validations for each value.
	 */
	private List<ValidationDef> valueValidations;

	/**
	 * Lov details, if this field type is LOV.
	 */
	private LovDetails lovDetails;
	
	/**
	 * Default value for this field.
	 */
	private String defaultValue;
	
	/**
	 * if this is read only field. Like id of the entity.
	 */
	private boolean readOnly;
	
	/**
	 * if this is displayable field. For example, password is not displayable.
	 */
	private boolean displayable;
	
	/**
	 * Indicates this field will be needed for backend processing.
	 */
	private boolean backend;
	
	/**
	 * Indicates this field holds multiple values.
	 */
	private boolean multiValued;
	
	/**
	 * For {@link FieldType#CUSTOM_TYPE} fields whose (element) type is a {@code @Model}, name of that
	 * model. Clients can use it to render nested model forms (for multi valued fields, as multi-row forms).
	 */
	private String customModelName;

	/**
	 * For multi-valued {@link FieldType#CUSTOM_TYPE} fields, number of nested-form columns per row.
	 * Defaults to 4 when not specified.
	 */
	private int columnCount = 4;

	/**
	 * For {@link FieldType#HTML} fields, visible editor height in text lines.
	 * Defaults to 5 when not specified.
	 */
	private int rowCount = 5;
	
	/**
	 * Compatible collection type that can be used for field value population.
	 */
	@JsonIgnore
	private Class<?> compatibleCollectionType;
	
	/**
	 * Java fields, which can be used to get further annotation on field.
	 */
	@JsonIgnore
	private Field field;
	
	/**
	 * Indicates that current field needs to occupy full width.
	 */
	private boolean fullWidth;

	/**
	 * When true, this field is the collapsed search form's default field.
	 */
	private boolean defaultSearchField;
	
	/**
	 * Format to be used for this field.
	 */
	private String format;
	
	/**
	 * Type of verification needed by field.
	 */
	private VerificationType verificationType;

	/**
	 * Language type when {@link FieldType#LANGUAGE} (JSON / XML / JSON_SCHEMA / PYTHON).
	 */
	private LanguageType languageType;

	/**
	 * Group name for file field.
	 */
	private String groupName;
	
	/**
	 * Instantiates a new field def.
	 *
	 * @param field the field
	 */
	public FieldDef(String id, Field field)
	{
		this.id = id;
		this.field = field;
	}
}
