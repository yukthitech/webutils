package com.webutils.common.form.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Used to mark a field as custom type.
 * @author akiran
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface CustomType
{
	/**
	 * Column count used when this custom type is rendered as a multi-row model form.
	 * Must be a divisor of 12 (1, 2, 3, 4, 6 or 12).
	 *
	 * @return number of fields per row in the nested form
	 */
	int columnCount() default 4;
}
