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

package com.webutils.services.form.model;

import java.lang.annotation.Annotation;
import java.lang.reflect.AnnotatedParameterizedType;
import java.lang.reflect.AnnotatedType;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.webutils.common.ValueWithToken;
import com.webutils.common.form.annotations.Color;
import com.webutils.common.form.annotations.CustomType;
import com.webutils.common.form.annotations.DateTime;
import com.webutils.common.form.annotations.DefaultSearchField;
import com.webutils.common.form.annotations.DefaultValue;
import com.webutils.common.form.annotations.File;
import com.webutils.common.form.annotations.Format;
import com.webutils.common.form.annotations.FullWidth;
import com.webutils.common.form.annotations.Html;
import com.webutils.common.form.annotations.Image;
import com.webutils.common.form.annotations.Language;
import com.webutils.common.form.annotations.Markdown;
import com.webutils.common.form.annotations.LOV;
import com.webutils.common.form.annotations.Model;
import com.webutils.common.form.annotations.MultilineText;
import com.webutils.common.form.annotations.NonDisplayable;
import com.webutils.common.form.annotations.Password;
import com.webutils.common.form.annotations.ReadOnly;
import com.webutils.common.form.captcha.Captcha;
import com.webutils.common.form.model.FieldDef;
import com.webutils.common.form.model.FieldType;
import com.webutils.common.form.model.LovDetails;
import com.webutils.common.form.model.LovType;
import com.webutils.common.form.model.ModelDef;
import com.webutils.common.form.model.ValidationDef;
import com.webutils.common.form.otp.Otp;
import com.webutils.common.form.otp.OtpVerification;
import com.webutils.services.form.lov.LovRef;
import com.yukthitech.utils.exceptions.InvalidConfigurationException;
import com.yukthitech.utils.exceptions.InvalidStateException;

/**
 * Builder for field definitions.
 * @author akiran
 */
@Component
public class FieldDefBuilder
{
	/**
	 * Builder to build field validations.
	 */
	@Autowired
	private ValidationDefBuilder validationDefBuilder;
	
	/**
	 * Used to LOV details on field-def, whose type is an enum.
	 * @param fieldDef Field def being built
	 * @param fieldType Field enum type
	 */
	private void getEnumLovDetails(FieldDef fieldDef, Class<?> fieldType)
	{
		fieldDef.setFieldType(FieldType.LIST_OF_VALUES);
		
		LovDetails lovDetails = new LovDetails();
		lovDetails.setLovType(LovType.STATIC_TYPE);
		lovDetails.setLovName(fieldType.getName());

		fieldDef.setLovDetails(lovDetails);
	}
	
	/**
	 * Gets LOV field details for field which is marked as LOV field. 
	 * @param fieldDef
	 * @param field
	 * @param parentCls
	 */
	private void getCustomLovDetails(Class<?> modelType, FieldDef fieldDef, Field field, Set<LovRef> requiredLovs)
	{
		LOV lovAnnotation = field.getAnnotation(LOV.class);
		
		fieldDef.setFieldType(FieldType.LIST_OF_VALUES);
		
		LovDetails lovDetails = new LovDetails();
		LovType lovType = LovType.valueOf(lovAnnotation.type().name());
		
		if(lovType == LovType.STATIC_TYPE)
		{
			throw new InvalidStateException("Static lov type is specified explicitly (it is derived implicitly for enum types) on field {}.{}", 
					modelType.getName(), field.getName());
		}
		
		lovDetails.setLovType(lovType);
		
		//add current lov as required lov, which would be validated
		//  at end of application load by Model def builder
		requiredLovs.add(new LovRef(lovAnnotation.name(), modelType.getName() + "." + field.getName(), lovDetails.getLovType()));
		
		lovDetails.setLovName(lovAnnotation.name());
		
		//fetch and validate parent field
		if(StringUtils.isNotBlank(lovAnnotation.parentField()))
		{
			try
			{
				modelType.getDeclaredField(lovAnnotation.parentField());
			}catch(Exception ex)
			{
				throw new InvalidStateException("Invalid lov-parent field name '{}' specified in field {}.{}", 
							lovAnnotation.parentField(), modelType.getName(), field.getName(), ex);
			}
			
			lovDetails.setParentField(lovAnnotation.parentField());
		}
		
		lovDetails.setActualType(FieldType.getFieldType(field.getType()));
		
		Class<?> lovFieldType = field.getType();
		
		if(fieldDef.isMultiValued())
		{
			ParameterizedType type = (ParameterizedType) field.getGenericType();
			
			if(type.getActualTypeArguments().length != 1)
			{
				throw new InvalidConfigurationException("Failed to determine collection type argument field (multiple parameter types) - {}.{}", modelType.getName(), field.getName());
			}
			
			Type paramType = type.getActualTypeArguments()[0];
			
			if(!(paramType instanceof Class))
			{
				throw new InvalidStateException("Failed to determine collection type argument field (non-class parameter type) - {}.{}", modelType.getName(), field.getName());
			}
			
			lovFieldType = (Class<?>) paramType;

			AnnotatedType annotatedType = field.getAnnotatedType();
			
			if(annotatedType instanceof AnnotatedParameterizedType)
			{
				AnnotatedType[] actualTypeArguments = ((AnnotatedParameterizedType)annotatedType).getAnnotatedActualTypeArguments();
				
				if(actualTypeArguments != null && actualTypeArguments.length == 1)
				{
					Annotation[] valueAnnotations = actualTypeArguments[0].getAnnotations();
					Collection<ValidationDef> valueValidations = validationDefBuilder.getValidations(valueAnnotations, lovFieldType);
					
					if(CollectionUtils.isNotEmpty(valueValidations))
					{
						fieldDef.setValueValidations(new ArrayList<>(valueValidations));
					}
				}
			}
		}
		
		if(String.class.equals(lovFieldType))
		{
			// String LOVs are always editable in the UI (values are labels). Annotation persist()
			// only controls whether newly typed options are saved server-side — it must not
			// flip editableLov off (that forces id-based yk-lov and breaks String models).
			lovDetails.setEditableLov(true);
			lovDetails.setPersist(lovAnnotation.persist());
		}
		else
		{
			if(
				!Long.class.equals(lovFieldType) && !long.class.equals(lovFieldType))
			{
				throw new InvalidConfigurationException("Non-long type used for LOV field: {}.{}", modelType.getName(), field.getName());
			}
		}

		fieldDef.setLovDetails(lovDetails);
	}

	/**
	 * If specified type is collection, then compatible concrete collection will be computed and returned. Null will be returned
	 * if specified type is not collection. Exception will be thrown if compatible collection type can not be found.
	 * @param type Type to be analyzed. 
	 * @return Compatible collection type for collection. For non-collection null will be returned.
	 */
	private Class<?> getCompatiableCollectionType(Class<?> type, Field field)
	{
		//if specified type is not collection return null
		if(!Collection.class.isAssignableFrom(type))
		{
			return null;
		}
		
		//if specified type is List and compatible with ArrayList
		if(type.isAssignableFrom(ArrayList.class))
		{
			return ArrayList.class;
		}
		
		//if specified type is Set and compatible with HashSet
		if(type.isAssignableFrom(HashSet.class))
		{
			return HashSet.class;
		}
		
		try
		{
			//return same type if it is concrete and can be instantiated with default constructor
			type.getConstructor().newInstance();
			return type;
		}catch(Exception ex)
		{
		}
		
		throw new InvalidConfigurationException("Invalid/unsupported collection type used '{}' for field - {}.{}", 
				type, field.getDeclaringClass().getName(), field.getName());
	}
	
	public FieldDef getFieldDef(ModelDef modelDef, Field field, Set<LovRef> requiredLovs)
	{
		Class<?> modelType = modelDef.getClazz();
		String fqn = modelType.getName() + "." + field.getName();
		
		FieldDef fieldDef = new FieldDef(modelDef.getName() + "." + field.getName(), field);
		
		fieldDef.setName(field.getName());
		
		fieldDef.setLabel(DefUtils.getLabel(field, field.getName()));
		fieldDef.setDescription(DefUtils.getDescription(field));
		
		//fetch and set the default value if any
		DefaultValue defaultValue = field.getAnnotation(DefaultValue.class);
		
		if(defaultValue != null)
		{
			if(StringUtils.isNotBlank(defaultValue.value()))
			{
				fieldDef.setDefaultValue(defaultValue.value());
			}
			else if(StringUtils.isNotBlank(defaultValue.resource()))
			{
				try
				{
					String value = IOUtils.toString(FieldDefBuilder.class.getResourceAsStream(defaultValue.resource()), Charset.defaultCharset());
	
					if(StringUtils.isNotBlank(value))
					{
						fieldDef.setDefaultValue(value);
					}
				}catch(Exception ex)
				{
					throw new InvalidStateException("An error occurred while fetching default value for field {} from configured resource: {}", 
							fqn, defaultValue.resource(), ex);
				}
			}
		}
		
		Class<?> fieldType = field.getType();
		Class<?> compatibleCollectionType = getCompatiableCollectionType(fieldType, field);
		
		if(compatibleCollectionType != null)
		{
			fieldDef.setMultiValued(true);
			fieldDef.setCompatibleCollectionType(compatibleCollectionType);

			ParameterizedType type = (ParameterizedType)field.getGenericType();
			
			if(type.getActualTypeArguments().length != 1)
			{
				throw new InvalidConfigurationException("Failed to determine collection type argument field - {}.{}", modelType.getName(), field.getName());
			}
			
			Type paramType = type.getActualTypeArguments()[0];
			
			if(!(paramType instanceof Class))
			{
				throw new InvalidConfigurationException("Failed to determine collection type argument field - {}.{}", modelType.getName(), field.getName());
			}
			
			fieldType = (Class<?>)paramType;
		}
		
		//if field is marked as dynamic LOV
		if(field.getAnnotation(LOV.class) != null)
		{
			getCustomLovDetails(modelType, fieldDef, field, requiredLovs);
		}
		else if(field.getAnnotation(DateTime.class) != null)
		{
			fieldDef.setFieldType(FieldType.DATE_TIME);
		}
		else if(field.getAnnotation(File.class) != null)
		{
			if(!String.class.isAssignableFrom(fieldType))
			{
				throw new InvalidStateException("Non String type is used for file field - {}", fqn);
			}
			
			fieldDef.setFieldType(FieldType.FILE);

			String groupName = field.getAnnotation(File.class).groupName();

			if(StringUtils.isNotBlank(groupName))
			{
				fieldDef.setGroupName(groupName);
			}
		}
		else if(field.getAnnotation(Image.class) != null)
		{
			if(!String.class.isAssignableFrom(fieldType))
			{
				throw new InvalidStateException("Non String type is used for image field - {}", fqn);
			}
			
			fieldDef.setFieldType(FieldType.IMAGE);

			String groupName = field.getAnnotation(Image.class).groupName();

			if(StringUtils.isNotBlank(groupName))
			{
				fieldDef.setGroupName(groupName);
			}
		}
		else if(field.getAnnotation(Captcha.class) != null)
		{
			if(!ValueWithToken.class.isAssignableFrom(fieldType))
			{
				throw new InvalidStateException("Non {} type is used for captcha field - {}", ValueWithToken.class.getName(), fqn);
			}
			
			fieldDef.setFieldType(FieldType.CAPTCHA);
		}
		else if(field.getAnnotation(Otp.class) != null)
		{
			if(!OtpVerification.class.isAssignableFrom(fieldType))
			{
				throw new InvalidStateException("Non {} type is used for field with OTP verification - {}", OtpVerification.class.getName(), fqn);
			}
			
			Otp needVerification = field.getAnnotation(Otp.class);
			
			fieldDef.setFieldType(FieldType.VERIFICATION);
			fieldDef.setVerificationType(needVerification.type());
		}
		//if field type is enum
		else if(fieldType.isEnum())
		{
			getEnumLovDetails(fieldDef, fieldType);
		}
		else if(field.getAnnotation(CustomType.class) != null || fieldType.getAnnotation(Model.class) != null)
		{
			fieldDef.setFieldType(FieldType.CUSTOM_TYPE);

			CustomType customType = field.getAnnotation(CustomType.class);
			if(customType != null)
			{
				fieldDef.setColumnCount(normalizeColumnCount(customType.columnCount()));
			}
			
			// nested models (single or collection element type) can be rendered by clients using model forms
			String customModelName = DefUtils.getModelName(fieldType);
			
			if(customModelName != null)
			{
				fieldDef.setCustomModelName(customModelName);
				
				if(fieldDef.isMultiValued())
				{
					fieldDef.setFullWidth(true);
				}
			}
		}
		//if it is a simple field
		else
		{
			FieldType dynFieldType = FieldType.getFieldType(fieldType);
			
			if(dynFieldType == null)
			{
				throw new InvalidStateException("Non supported data type '{}' found for model field - {}", fieldType.getName(), fqn);
			}
			
			//if field is string field, check if it needs to be multi-lined or simple string
			if(dynFieldType == FieldType.STRING)
			{
				if(field.getAnnotation(MultilineText.class) != null)
				{
					fieldDef.setFieldType(FieldType.MULTI_LINE_STRING);
				}
				else if(field.getAnnotation(Password.class) != null)
				{
					fieldDef.setFieldType(FieldType.PASSWORD);
				}
				else if(field.getAnnotation(Html.class) != null)
				{
					Html html = field.getAnnotation(Html.class);
					fieldDef.setFieldType(FieldType.HTML);
					fieldDef.setFullWidth(true);
					fieldDef.setRowCount(normalizeRowCount(html.rowCount()));
				}
				else if(field.getAnnotation(Markdown.class) != null)
				{
					fieldDef.setFieldType(FieldType.MARKDOWN);
					fieldDef.setFullWidth(true);
				}
				else if(field.getAnnotation(Language.class) != null)
				{
					Language language = field.getAnnotation(Language.class);
					fieldDef.setFieldType(FieldType.LANGUAGE);
					fieldDef.setLanguageType(language.value());
					fieldDef.setFullWidth(true);
				}
				else if(field.getAnnotation(Color.class) != null)
				{
					fieldDef.setFieldType(FieldType.COLOR);
				}
				else
				{
					fieldDef.setFieldType(FieldType.STRING);
				}
			}
			//else set the field type
			else
			{
				fieldDef.setFieldType(dynFieldType);
			}
		}
		
		//set other flags of field def
		fieldDef.setReadOnly( field.getAnnotation(ReadOnly.class) != null );
		
		NonDisplayable nonDisplayable = field.getAnnotation(NonDisplayable.class);
		fieldDef.setDisplayable(nonDisplayable == null);
		fieldDef.setBackend(nonDisplayable != null && nonDisplayable.backend());
		fieldDef.setDefaultSearchField(field.getAnnotation(DefaultSearchField.class) != null);
		
		//if full width is not set because of data type, then check for FullWidth annotation
		if(!fieldDef.isFullWidth())
		{
			fieldDef.setFullWidth( field.getAnnotation(FullWidth.class) != null );
		}
		
		//set format if it is specified
		if(field.getAnnotation(Format.class) != null)
		{
			String format = field.getAnnotation(Format.class).value();
			
			if(StringUtils.isNotBlank(format))
			{
				fieldDef.setFormat(format);
			}
		}
		
		//fetch validation details
		Collection<ValidationDef> validations = validationDefBuilder.getValidations(field);

		//set validators to field-def if not empty
		if(CollectionUtils.isNotEmpty(validations))
		{
			fieldDef.setValidations(new ArrayList<>(validations));
		}
		
		return fieldDef;
	}

	/**
	 * Returns a Bootstrap-compatible column count. Invalid values fall back to 4.
	 *
	 * @param columnCount requested nested-form column count
	 * @return a divisor of 12, or 4 when the requested value is not usable
	 */
	private int normalizeColumnCount(int columnCount)
	{
		if(columnCount == 1 || columnCount == 2 || columnCount == 3 || columnCount == 4
				|| columnCount == 6 || columnCount == 12)
		{
			return columnCount;
		}

		return 4;
	}

	/**
	 * Returns a usable HTML editor row count. Invalid values fall back to 5.
	 *
	 * @param rowCount requested editor height in text lines
	 * @return the requested count when it is at least 1, otherwise 5
	 */
	private int normalizeRowCount(int rowCount)
	{
		if(rowCount >= 1)
		{
			return rowCount;
		}

		return 5;
	}
}
