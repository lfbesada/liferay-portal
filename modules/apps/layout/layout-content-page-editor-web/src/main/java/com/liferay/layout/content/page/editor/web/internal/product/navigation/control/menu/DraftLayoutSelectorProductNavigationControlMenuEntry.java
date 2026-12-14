/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.product.navigation.control.menu;

import com.liferay.layout.content.page.editor.constants.ContentPageEditorPortletKeys;
import com.liferay.layout.content.page.editor.web.internal.manager.DraftLayoutSelectorManager;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.template.react.renderer.ComponentDescriptor;
import com.liferay.portal.template.react.renderer.ReactRenderer;
import com.liferay.product.navigation.control.menu.BaseProductNavigationControlMenuEntry;
import com.liferay.product.navigation.control.menu.ProductNavigationControlMenuEntry;
import com.liferay.product.navigation.control.menu.constants.ProductNavigationControlMenuCategoryKeys;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.Writer;

import java.util.Locale;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(
	property = {
		"product.navigation.control.menu.category.key=" + ProductNavigationControlMenuCategoryKeys.TOOLS,
		"product.navigation.control.menu.entry.order:Integer=110"
	},
	service = ProductNavigationControlMenuEntry.class
)
public class DraftLayoutSelectorProductNavigationControlMenuEntry
	extends BaseProductNavigationControlMenuEntry {

	@Override
	public String getLabel(Locale locale) {
		return null;
	}

	@Override
	public String getURL(HttpServletRequest httpServletRequest) {
		return null;
	}

	@Override
	public boolean includeIcon(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws IOException {

		Writer writer = httpServletResponse.getWriter();

		writer.write("<li class=\"control-menu-nav-item\">");

		try {
			_reactRenderer.renderReact(
				new ComponentDescriptor(
					"{DraftLayoutSelector} from " +
						"layout-content-page-editor-web"),
				HashMapBuilder.<String, Object>put(
					"draftLayouts",
					_getDraftLayoutsJSONArray(httpServletRequest)
				).put(
					"getDraftLayoutsURL",
					_getDraftLayoutsURL(httpServletRequest)
				).build(),
				httpServletRequest, writer);
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(exception);
			}
		}

		writer.write("</li>");

		return true;
	}

	@Override
	public boolean isRelevant(HttpServletRequest httpServletRequest) {
		return _isEditMode(httpServletRequest);
	}

	@Override
	public boolean isShow(HttpServletRequest httpServletRequest)
		throws PortalException {

		if (!_isEditMode(httpServletRequest)) {
			return false;
		}

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (!FeatureFlagManagerUtil.isEnabled(
				themeDisplay.getCompanyId(), "LPD-72278")) {

			return false;
		}

		Layout layout = themeDisplay.getLayout();

		if (!layout.isDraftLayout() || layout.isTypeUtility() ||
			layout.isTypeAssetDisplay()) {

			return false;
		}

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(layout.getClassPK());

		if (layoutPageTemplateEntry != null) {
			return false;
		}

		return super.isShow(httpServletRequest);
	}

	private JSONArray _getDraftLayoutsJSONArray(
		HttpServletRequest httpServletRequest) {

		return _draftLayoutSelectorManager.getDraftLayoutsJSONArray(
			ParamUtil.getString(httpServletRequest, "p_l_back_url"),
			ParamUtil.getString(httpServletRequest, "redirect"),
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY));
	}

	private String _getDraftLayoutsURL(HttpServletRequest httpServletRequest) {
		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		return HttpComponentsUtil.addParameters(
			themeDisplay.getURLCurrent(), "p_p_id",
			ContentPageEditorPortletKeys.CONTENT_PAGE_EDITOR_PORTLET,
			"p_p_lifecycle", "2", "p_p_resource_id",
			"/layout_content_page_editor/get_draft_layouts");
	}

	private boolean _isEditMode(HttpServletRequest httpServletRequest) {
		String mode = ParamUtil.getString(
			httpServletRequest, "p_l_mode", Constants.VIEW);

		return mode.equals(Constants.EDIT);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		DraftLayoutSelectorProductNavigationControlMenuEntry.class);

	@Reference
	private DraftLayoutSelectorManager _draftLayoutSelectorManager;

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference
	private ReactRenderer _reactRenderer;

}