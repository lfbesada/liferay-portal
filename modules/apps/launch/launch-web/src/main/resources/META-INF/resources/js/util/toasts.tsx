/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton from '@clayui/button';
import {openToast} from 'frontend-js-components-web';
import {escapeHTML} from 'frontend-js-web';
import React from 'react';

export function openErrorToast(message: string): void {
	openToast({
		message: escapeHTML(message),
		type: 'danger',
	});
}

export function openSuccessToast(
	message: string,
	editURL?: string | null
): void {
	openToast({
		message: escapeHTML(message),
		toastProps: {
			actions: editURL && (
				<ClayButton
					displayType="success"
					onClick={() => window.location.assign(editURL)}
					size="sm"
				>
					{Liferay.Language.get('edit')}
				</ClayButton>
			),
		},
		type: 'success',
	});
}
