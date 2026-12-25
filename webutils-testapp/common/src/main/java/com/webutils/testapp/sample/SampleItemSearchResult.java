package com.webutils.testapp.sample;

import com.webutils.common.form.annotations.Label;
import com.webutils.common.form.annotations.Model;
import com.webutils.common.form.annotations.NonDisplayable;
import com.yukthitech.persistence.repository.annotations.Field;

import lombok.Data;

/**
 * Search result row for sampleItemSearch (yk-search-results).
 */
@Data
@Model(name = "SampleItemSearchResult")
public class SampleItemSearchResult
{
	@NonDisplayable(backend = true)
	@Field("id")
	private Long id;

	@Label("Name")
	@Field("name")
	private String name;

	@Label("Category")
	@Field("category")
	private String category;

	@Label("Status")
	@Field("status")
	private String status;

	@Label("Description")
	@Field("description")
	private String description;
}
