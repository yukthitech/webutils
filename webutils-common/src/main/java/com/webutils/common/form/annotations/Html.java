package com.webutils.common.form.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Used to mark a string field, as html content field.
 * @author akiran
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Html
{
	/**
	 * Visible editor height in text lines. The editor keeps this height and scrolls internally.
	 * @return row count, default 5
	 */
	public int rowCount() default 5;
}
