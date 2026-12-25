import {$logger, $utils} from "./common.js";

/**
 * Day (date without time) helpers used by date validations. Does not depend on external date libraries.
 */
var $dateDayUtil = {
	/**
	 * Converts the specified value (Date, epoch millis, yyyy-MM-dd string, or string in the model's
	 * js date format) into local-midnight timestamp. Returns NaN when value is empty or not parsable.
	 */
	"toDay": function(value, jsDateFormat) {
		if(value === null || value === undefined || value === "") {
			return NaN;
		}

		var date = null;

		if(value instanceof Date) {
			date = value;
		} else if(typeof value === "number") {
			date = new Date(value);
		} else if(typeof value === "string") {
			var iso = /^(\d{4})-(\d{1,2})-(\d{1,2})/.exec(value);
			var other = /^(\d{1,2})[\/\-.](\d{1,2})[\/\-.](\d{4})$/.exec(value);

			if(iso) {
				date = new Date(Number(iso[1]), Number(iso[2]) - 1, Number(iso[3]));
			} else if(other) {
				var monthFirst = jsDateFormat && /^M/i.test(jsDateFormat) && !/^D/i.test(jsDateFormat);
				date = monthFirst
					? new Date(Number(other[3]), Number(other[1]) - 1, Number(other[2]))
					: new Date(Number(other[3]), Number(other[2]) - 1, Number(other[1]));
			} else {
				date = new Date(value);
			}
		}

		if(!date || isNaN(date.getTime())) {
			return NaN;
		}

		return new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime();
	},

	/**
	 * Local-midnight timestamp of today.
	 */
	"today": function() {
		var now = new Date();
		return new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
	},

	/**
	 * Compares the day of value with the day of the model field specified in config. Empty or
	 * unparsable values are treated as valid.
	 */
	"compareWithField": function(config, value, model, comparator) {
		var otherValue = (model && config) ? model[config.field] : null;
		var day = this.toDay(value, config ? config.jsDateFormat : null);
		var other = this.toDay(otherValue, config ? config.jsDateFormat : null);

		if(isNaN(day) || isNaN(other)) {
			return true;
		}

		return comparator(day, other);
	}
};

export var $validationService = {
	"dataTypePatterns": {
		"INTEGER": /^\d+$/,
		"FLOAT": /^\d+\.\d+$/,
		"DECIMAL": /^\d+\.\d+$/,
		"BOOLEAN": /(true)|(false)/
	},
	
	"defaultMessages": {
		"minLength" : "Min length of value should be ${value}",
		"maxLength" : "Max length of value can be ${value}",
		"pattern" : "Value is not matching with required pattern",
		"mispattern" : "Value is matching with unwanted pattern",
		
		"required" : "Value is mandatory",
		"mandatoryOption" : "Value is mandatory for fields ${validation.config.fields}",
		"matchWith" : "Value is not matching with ${validation.config.field}",
		
		"futureOrToday" : "Value should be greater than or equal to today",
		"greaterThanDateField" : "Value should be greater than field ${validation.config.field}",
		"greaterThanEqualsDateField" : "Value should be greater than or equal to field ${value}",
		"lessThanDateField" : "Value should be less than field ${value}",
		"lessThanEqualsDateField" : "Value should be less than or equal to field ${value}",
		"pastOrToday" : "Value should be less than or equal to today",
		
		"greaterThan" : "Value should be greater than field ${validation.config.field}",
		"greaterThanEquals" : "Value should be greater than or equal to field ${validation.config.field}",
		"lessThan" : "Value should be less than field ${validation.config.field}",
		"lessThanEquals" : "Value should be less than or equal to field ${validation.config.field}",
		
		"minValue" : "Value should be greater than or equal to ${validation.config.value}",
		"maxValue" : "Value should be less than or equal to ${validation.config.value}"
	},
		
	"validators": {
		
		/**
		 * Helper (not a validator): true if the value is not provided. Unlike a falsy check, 0 is treated as provided.
		 */
		"isBlank": function(value) {
			return value === null || value === undefined || value === '';
		},
		
		/////////////////////////////////////////////////////////
		//String related validations
		////////////////////////////////////////////////////////////
		"maxLength" : function(config, value) {
			// for multi valued fields, size of the list is validated (same as server)
			if(!Array.isArray(value) && (typeof value) != 'string')
			{
				return true;
			}
			
			if(value.length > config.value)
			{
				return false;
			}
			
			return true;
		},
		"minLength" : function(config, value) {
			// for multi valued fields, size of the list is validated (same as server)
			if(!Array.isArray(value) && (typeof value) != 'string')
			{
				return true;
			}
			
			if(value.length < config.value)
			{
				return false;
			}
			
			return true;
		},
		"pattern" : function(config, value) {
			if((typeof value) != 'string')
			{
				return true;
			}
			
			if(value.length == 0)
			{
				return true;
			}
			
			var pattern = new RegExp("^" + config.regexp + "$");
			
			if(!pattern.test(value))
			{
				return false;
			}
			
			return true;
		},
		"mispattern" : function(config, value) {
			if((typeof value) != 'string')
			{
				return true;
			}
			
			if(value.length == 0)
			{
				return true;
			}

			var pattern = new RegExp(config.regexp);
			
			if(pattern.test(value))
			{
				return false;
			}
			
			return true;
		},
		
		
		/////////////////////////////////////////////////////////
		//Generic validations
		////////////////////////////////////////////////////////////
		"required" : function(config, value) {
			if(value == null || value == undefined)
			{
				return false;
			}
			
			// empty multi valued field is considered as no value
			if(Array.isArray(value) && value.length == 0)
			{
				return false;
			}
			
			if((typeof value) == 'string')
			{
				if(value.trim().length <= 0)
				{
					return false;
				}
			}
			
			return true;
		},
		"mandatoryOption" : function(config, value, model) {
			if(value)
			{
				return true;
			}
			
			var otherFieldNames = config.fields;
			
			for(var i = 0; i < otherFieldNames.length; i++)
			{
				if(model[otherFieldNames[i]])
				{
					return true;
				}
			}

			return false;
		},
		
		"matchWith" : function(config, value, model) {
			var otherValue = model[config.field];
			
			if(!value || !otherValue)
			{
				return true;
			}
			
			if(value == otherValue)
			{
				return true;
			}
			
			return false;
		},
		
		/////////////////////////////////////////////////////////
		//Date related validations
		////////////////////////////////////////////////////////////
		"futureOrToday" : function(config, value) {
			var day = $dateDayUtil.toDay(value, config ? config.jsDateFormat : null);
			return isNaN(day) || day >= $dateDayUtil.today();
		},
		"greaterThanDateField" : function(config, value, model) {
			return $dateDayUtil.compareWithField(config, value, model, function(day, other) { return day > other; });
		},
		"greaterThanEqualsDateField" : function(config, value, model) {
			return $dateDayUtil.compareWithField(config, value, model, function(day, other) { return day >= other; });
		},
		"lessThanDateField" : function(config, value, model) {
			return $dateDayUtil.compareWithField(config, value, model, function(day, other) { return day < other; });
		},
		"lessThanEqualsDateField" : function(config, value, model) {
			return $dateDayUtil.compareWithField(config, value, model, function(day, other) { return day <= other; });
		},
		"pastOrToday" : function(config, value) {
			var day = $dateDayUtil.toDay(value, config ? config.jsDateFormat : null);
			return isNaN(day) || day <= $dateDayUtil.today();
		},
		
		/////////////////////////////////////////////////////////
		//Number related validations
		////////////////////////////////////////////////////////////
		"greaterThan" : function(config, value, model) {
			var otherValue = (model && config) ? model[config.field] : null;
			
			if(this.isBlank(value) || this.isBlank(otherValue))
			{
				return true;
			}
			
			if(Number(value) <= Number(otherValue))
			{
				return false;
			}
			
			return true;
		},
		"greaterThanEquals" : function(config, value, model) {
			var otherValue = (model && config) ? model[config.field] : null;
			
			if(this.isBlank(value) || this.isBlank(otherValue))
			{
				return true;
			}
			
			if(Number(value) < Number(otherValue))
			{
				return false;
			}
			
			return true;
		},
		"lessThan" : function(config, value, model) {
			var otherValue = (model && config) ? model[config.field] : null;
			
			if(this.isBlank(value) || this.isBlank(otherValue))
			{
				return true;
			}
			
			if(Number(value) >= Number(otherValue))
			{
				return false;
			}
			
			return true;
		},
		"lessThanEquals" : function(config, value, model) {
			var otherValue = (model && config) ? model[config.field] : null;
			
			if(this.isBlank(value) || this.isBlank(otherValue))
			{
				return true;
			}
			
			if(Number(value) > Number(otherValue))
			{
				return false;
			}
			
			return true;
		},
		"minValue" : function(config, value) {
			if(this.isBlank(value))
			{
				return true;
			}
			
			if(Number(value) < config.value)
			{
				return false;
			}
			
			return true;
		},
		"maxValue" :function(config, value) {
			if(this.isBlank(value))
			{
				return true;
			}
			
			if(Number(value) > config.value)
			{
				return false;
			}
			
			return true;
		},
	},
	
	"validate": function(dataType, validations, value, model) 
	{
		if(!validations || validations.length == 0)
		{
			return;
		}
		
		for(var validation of validations)
		{
			if(!this.validators[validation.name])
			{
				$logger.warn("Invalid validator used: " + validation.name);
				continue;
			}
			
			if(!this.validators[validation.name](validation.config, value, model))
			{
				var context = {
					"validation": validation,
					"value": value,
					"model": model
				};
				
				var mssg = validation.errorMessage;
				mssg = mssg ? mssg : this.defaultMessages[validation.name];
				
				throw {
					"validation": validation,
					"message": $utils.processTemplate(mssg, context)
				};
			}
		}
	}
}