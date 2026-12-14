/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.manager;

import com.liferay.launch.set.details.LaunchSetDetails;
import com.liferay.launch.set.details.provider.LaunchSetDetailsProvider;
import com.liferay.launch.set.permission.LaunchSetPermission;
import com.liferay.launch.url.provider.LaunchSetEditURLProvider;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import java.util.Comparator;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(service = DraftLayoutSelectorManager.class)
public class DraftLayoutSelectorManager {

	public JSONArray getDraftLayoutsJSONArray(
		String backURL, String redirect, ThemeDisplay themeDisplay) {

		Layout layout = themeDisplay.getLayout();

		Layout draftLayout = layout;

		if (layout.getLaunchSetId() > 0) {
			draftLayout = _layoutLocalService.fetchDraftLayout(
				layout.getClassPK());
		}

		return JSONUtil.concat(
			JSONUtil.put(
				_getDraftLayoutJSONObject(
					backURL, false, draftLayout,
					_language.get(themeDisplay.getLocale(), "main"),
					WorkflowConstants.STATUS_ANY, redirect, themeDisplay)),
			_getLaunchSetDraftLayoutsJSONArray(
				backURL, layout.getClassPK(), redirect, themeDisplay));
	}

	private JSONObject _getDraftLayoutJSONObject(
		String backURL, boolean disabled, Layout draftLayout, String label,
		int launchSetStatus, String redirect, ThemeDisplay themeDisplay) {

		boolean active = draftLayout.getPlid() == themeDisplay.getPlid();

		return JSONUtil.put(
			"active", active
		).put(
			"disabled", disabled
		).put(
			"href",
			() -> {
				if (active || disabled) {
					return null;
				}

				return _getEditURL(
					backURL, draftLayout, redirect, themeDisplay);
			}
		).put(
			"label", label
		).put(
			"launchSetId", draftLayout.getLaunchSetId()
		).put(
			"launchSetStatus", launchSetStatus
		);
	}

	private String _getEditURL(
			String backURL, Layout draftLayout, String redirect,
			ThemeDisplay themeDisplay)
		throws PortalException {

		String editURL = _portal.getLayoutFullURL(draftLayout, themeDisplay);

		if (Validator.isNotNull(backURL)) {
			editURL = HttpComponentsUtil.addParameters(
				editURL, "p_l_back_url", backURL);
		}

		if (Validator.isNotNull(redirect)) {
			editURL = HttpComponentsUtil.addParameters(
				editURL, "redirect", redirect);
		}

		return HttpComponentsUtil.addParameters(
			_launchSetEditURLProvider.getEditURL(
				draftLayout.getLaunchSetId(), editURL),
			"p_l_mode", Constants.EDIT);
	}

	private JSONArray _getLaunchSetDraftLayoutsJSONArray(
		String backURL, long classPK, String redirect,
		ThemeDisplay themeDisplay) {

		String restrictedLaunchSetLabel = _language.get(
			themeDisplay.getLocale(), "restricted-launch");

		List<JSONObject> launchSetDraftLayoutJSONObjects =
			TransformUtil.transform(
				_layoutLocalService.fetchDraftLayouts(classPK),
				draftLayout -> {
					long launchSetId = draftLayout.getLaunchSetId();

					if (launchSetId <= 0) {
						return null;
					}

					LaunchSetDetails launchSetDetails =
						_launchSetDetailsProvider.fetchLaunchSetDetails(
							launchSetId);

					if (launchSetDetails == null) {
						return null;
					}

					boolean disabled = !_launchSetPermission.contains(
						themeDisplay.getPermissionChecker(), launchSetId,
						ActionKeys.VIEW);

					return _getDraftLayoutJSONObject(
						backURL, disabled, draftLayout,
						disabled ? restrictedLaunchSetLabel :
							launchSetDetails.getName(),
						disabled ? WorkflowConstants.STATUS_ANY :
							launchSetDetails.getStatus(),
						redirect, themeDisplay);
				});

		launchSetDraftLayoutJSONObjects.sort(
			Comparator.comparing(
				launchSetDraftLayoutJSONObject ->
					launchSetDraftLayoutJSONObject.getString("label"),
				String.CASE_INSENSITIVE_ORDER));

		return JSONUtil.putAll(launchSetDraftLayoutJSONObjects.toArray());
	}

	@Reference
	private Language _language;

	@Reference
	private LaunchSetDetailsProvider _launchSetDetailsProvider;

	@Reference
	private LaunchSetEditURLProvider _launchSetEditURLProvider;

	@Reference
	private LaunchSetPermission _launchSetPermission;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private Portal _portal;

}