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

import java.lang.reflect.AnnotatedElement;

import org.apache.commons.lang3.StringUtils;

import com.webutils.common.form.annotations.Description;
import com.webutils.common.form.annotations.Label;
import com.webutils.common.form.annotations.Model;

/**
 * Util methods used across factories
 * @author akiran
 */
public class DefUtils
{
	/**
	 * Computes default label by converting camel case names to space separated labels
	 * @param name Name to be converted into label
	 * @return computed label
	 */
	private static String getDefaultLabel(String name)
	{
		char ch = name.charAt(0);
		String label = Character.toUpperCase(ch) + name.substring(1);
		label = label.replaceAll("([A-Z])", " $1");

		return label.trim();
	}
	
	/**
	 * Tries to fetch label based {@link Label} annotation. If not present, tries to fetch label from message source,
	 * if not found converts "name" into space delimited string and returns the same. 
	 * @param element Element for which label needs to be computed
	 * @param name Simple name of the element
	 * @return Computed label
	 */
	public static String getLabel(AnnotatedElement element, String name)
	{
		//try to fetch based on Label annotation
		Label label = element.getAnnotation(Label.class);
		
		if(label != null)
		{
			return label.value();
		}
		
		//convert element name into label
		return getDefaultLabel(name);
	}

	/**
	 * Tries to fetch label based {@link Label} annotation. If not present, tries to fetch label from message source,
	 * if not found converts "name" into space delimited string and returns the same. 
	 * @param element Element for which label needs to be computed
	 * @return Computed label
	 */
	public static String getDescription(AnnotatedElement element)
	{
		//try to fetch based on Label annotation
		Description desc = element.getAnnotation(Description.class);
		
		if(desc != null)
		{
			return desc.value();
		}
		
		return null;
	}

	/**
	 * Fetches the model name of the specified type, which should be annotated with {@link Model}.
	 * Name specified on the annotation is used, if not specified simple name of the class is used.
	 * @param beanType Type for which model name needs to be computed
	 * @return Model name, or null if the type is not annotated with {@link Model}
	 */
	public static String getModelName(Class<?> beanType)
	{
		Model model = beanType.getAnnotation(Model.class);
		
		if(model == null)
		{
			return null;
		}
		
		return StringUtils.isBlank(model.name()) ? beanType.getSimpleName() : model.name();
	}
}
