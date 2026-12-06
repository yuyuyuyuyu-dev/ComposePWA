import js from "@eslint/js";
import json from "@eslint/json";
import globals from "globals";

export default [
	{
		files: ["**/*.js", "**/*.cjs"],
		...js.configs.recommended,
	},
	{
		files: ["**/registerServiceWorker.js"],
		languageOptions: {
			sourceType: "script",
			globals: { ...globals.browser },
		},
	},
	{
		files: ["**/serviceWorker.js"],
		languageOptions: {
			sourceType: "script",
			globals: { ...globals.serviceworker, workbox: "readonly" },
		},
	},
	{
		files: [
			"**/workbox-config-*.cjs",
			"**/workbox-inject-manifest-config-*.cjs",
		],
		languageOptions: {
			sourceType: "commonjs",
			globals: { ...globals.node },
		},
	},
	{
		files: ["**/*.json"],
		language: "json/json",
		...json.configs.recommended,
	},
];
