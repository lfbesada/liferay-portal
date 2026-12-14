/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.launch.web.internal.struts;

import com.liferay.launch.entry.manager.LaunchEntryManager;
import com.liferay.launch.entry.manager.LaunchEntryManagerRegistry;
import com.liferay.launch.url.provider.LaunchSetEditURLProvider;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.portlet.RequestBackedPortletURLFactoryUtil;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.servlet.ServletResponseUtil;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.ParamUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.Serializable;

import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Sandro Chinea
 */
@Component(
	property = "path=/portal/get_launch_entry_edit_url",
	service = StrutsAction.class
)
public class GetLaunchEntryEditURLStrutsAction implements StrutsAction {

	@Override
	public String execute(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws Exception {

		ObjectEntry objectEntry = _objectEntryService.getObjectEntry(
			ParamUtil.getLong(httpServletRequest, "launchEntryId"));

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinition(
				objectEntry.getCompanyId(), "LaunchEntry");

		if ((objectDefinition == null) ||
			(objectDefinition.getObjectDefinitionId() !=
				objectEntry.getObjectDefinitionId())) {

			httpServletResponse.sendError(HttpServletResponse.SC_NOT_FOUND);

			return null;
		}

		Map<String, Serializable> values = objectEntry.getValues();

		LaunchEntryManager launchEntryManager =
			_launchEntryManagerRegistry.getLaunchEntryManager(
				MapUtil.getString(values, "className"));

		if (launchEntryManager == null) {
			httpServletResponse.sendError(HttpServletResponse.SC_NOT_FOUND);

			return null;
		}

		LaunchEntryManager.Draft draft = launchEntryManager.fetchDraft(
			MapUtil.getLong(values, "classPK"),
			MapUtil.getLong(values, "draftId"));

		if (draft == null) {
			httpServletResponse.sendError(HttpServletResponse.SC_NOT_FOUND);

			return null;
		}

		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextFactory.getInstance(httpServletRequest));

		try {
			httpServletResponse.setContentType(ContentTypes.APPLICATION_JSON);

			ServletResponseUtil.write(
				httpServletResponse,
				JSONUtil.put(
					"editURL",
					_launchSetEditURLProvider.getEditURL(
						MapUtil.getLong(
							values, "r_launchSetToLaunchEntries_l_launchSetId"),
						draft.getEditURL(
							ParamUtil.getString(httpServletRequest, "redirect"),
							RequestBackedPortletURLFactoryUtil.create(
								httpServletRequest)))
				).toString());
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		return null;
	}

	@Reference
	private LaunchEntryManagerRegistry _launchEntryManagerRegistry;

	@Reference
	private LaunchSetEditURLProvider _launchSetEditURLProvider;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectEntryService _objectEntryService;

}