/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.form.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.constants.DDMPortletKeys;
import com.liferay.dynamic.data.mapping.exception.FormInstanceSettingsStorageTypeException;
import com.liferay.dynamic.data.mapping.model.DDMFormInstance;
import com.liferay.dynamic.data.mapping.service.DDMFormInstanceLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.portlet.PortletConfigFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Paulo Pereira
 */
@RunWith(Arquillian.class)
public class SaveFormInstanceMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testSaveFormInstanceWithAvailableStorageType()
		throws Exception {

		_saveFormInstance("default");

		List<DDMFormInstance> ddmFormInstances =
			_ddmFormInstanceLocalService.getFormInstances(_group.getGroupId());

		DDMFormInstance ddmFormInstance = ddmFormInstances.get(0);

		Assert.assertEquals("default", ddmFormInstance.getStorageType());

		Assert.assertEquals(
			ddmFormInstances.toString(), 1, ddmFormInstances.size());
	}

	@Test
	public void testSaveFormInstanceWithUnavailableStorageType()
		throws Exception {

		try {
			_saveFormInstance("<img src=x onerror=alert(document.domain)>");

			Assert.fail();
		}
		catch (Exception exception) {
			Assert.assertTrue(
				exception.toString(),
				exception instanceof FormInstanceSettingsStorageTypeException);
		}

		Assert.assertEquals(
			0,
			_ddmFormInstanceLocalService.getFormInstancesCount(
				_group.getGroupId()));
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			String storageType)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		String languageId = LocaleUtil.toLanguageId(
			LocaleUtil.getSiteDefault());

		mockLiferayPortletActionRequest.addParameter(
			"description",
			JSONUtil.put(
				languageId, ""
			).toString());
		mockLiferayPortletActionRequest.addParameter(
			"name",
			JSONUtil.put(
				languageId, "Form"
			).toString());
		mockLiferayPortletActionRequest.addParameter(
			"serializedFormBuilderContext",
			_getSerializedFormBuilderContext(languageId));

		mockLiferayPortletActionRequest.addParameter(
			"groupId", String.valueOf(_group.getGroupId()));
		mockLiferayPortletActionRequest.addParameter(
			"serializedSettingsContext",
			_getSerializedSettingsContext(storageType));

		Portlet portlet = _portletLocalService.getPortletById(
			DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM_ADMIN);

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG,
			PortletConfigFactoryUtil.create(portlet, null));

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, DDMPortletKeys.DYNAMIC_DATA_MAPPING_FORM_ADMIN);

		ThemeDisplay themeDisplay = ContentLayoutTestUtil.getThemeDisplay(
			_companyLocalService.getCompany(_group.getCompanyId()), _group,
			LayoutTestUtil.addTypePortletLayout(_group.getGroupId()));

		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()));
		themeDisplay.setUser(TestPropsValues.getUser());

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockLiferayPortletActionRequest;
	}

	private String _getSerializedFormBuilderContext(String languageId) {
		JSONObject textFieldJSONObject = JSONUtil.put(
			"fieldName", "Text1"
		).put(
			"name", "Text1"
		).put(
			"settingsContext",
			JSONUtil.put(
				"pages",
				JSONUtil.putAll(
					JSONUtil.put(
						"rows",
						JSONUtil.putAll(
							JSONUtil.put(
								"columns",
								JSONUtil.putAll(
									JSONUtil.put(
										"fields",
										JSONUtil.putAll(
											JSONUtil.put(
												"dataType", "string"
											).put(
												"fieldName", "label"
											).put(
												"localizable", true
											).put(
												"localizedValue",
												JSONUtil.put(
													languageId, "Question")
											).put(
												"type", "text"
											),
											JSONUtil.put(
												"dataType", "string"
											).put(
												"fieldName", "name"
											).put(
												"type", "text"
											).put(
												"value", "Text1"
											),
											JSONUtil.put(
												"dataType", "string"
											).put(
												"fieldName", "fieldReference"
											).put(
												"type", "text"
											).put(
												"value", "Text1"
											),
											JSONUtil.put(
												"dataType", "string"
											).put(
												"fieldName", "dataType"
											).put(
												"type", "text"
											).put(
												"value", "string"
											)))))))))
		).put(
			"type", "text"
		);

		return JSONUtil.put(
			"availableLanguageIds", JSONUtil.putAll(languageId)
		).put(
			"defaultLanguageId", languageId
		).put(
			"pages",
			JSONUtil.putAll(
				JSONUtil.put(
					"description", JSONUtil.put(languageId, "")
				).put(
					"rows",
					JSONUtil.putAll(
						JSONUtil.put(
							"columns",
							JSONUtil.putAll(
								JSONUtil.put(
									"fields",
									JSONUtil.putAll(textFieldJSONObject)
								).put(
									"size", 12
								))))
				).put(
					"title", JSONUtil.put(languageId, "")
				))
		).put(
			"paginationMode", "wizard"
		).put(
			"rules", JSONFactoryUtil.createJSONArray()
		).toString();
	}

	private String _getSerializedSettingsContext(String storageType) {
		return JSONUtil.put(
			"pages",
			JSONUtil.putAll(
				JSONUtil.put(
					"rows",
					JSONUtil.putAll(
						JSONUtil.put(
							"columns",
							JSONUtil.putAll(
								JSONUtil.put(
									"fields",
									JSONUtil.putAll(
										JSONUtil.put(
											"fieldName", "neverExpire"
										).put(
											"value", true
										),
										JSONUtil.put(
											"fieldName", "storageType"
										).put(
											"value",
											JSONUtil.putAll(storageType)
										))))))))
		).toString();
	}

	private void _saveFormInstance(String storageType) throws Exception {
		ReflectionTestUtil.invoke(
			_mvcActionCommand, "doService",
			new Class<?>[] {
				ActionRequest.class, ActionResponse.class,
				LiferayPortletURL.class
			},
			_getMockLiferayPortletActionRequest(storageType),
			new MockLiferayPortletActionResponse(),
			new MockLiferayPortletURL());
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DDMFormInstanceLocalService _ddmFormInstanceLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject(
		filter = "mvc.command.name=/dynamic_data_mapping_form/save_form_instance"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private PortletLocalService _portletLocalService;

}