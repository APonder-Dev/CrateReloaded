package com.hazebyte.crate.api.crate.reward;

import com.google.common.base.Strings;
import com.hazebyte.crate.api.util.Messenger;
import com.hazebyte.crate.api.util.Messages;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class RewardLine {

	private String rewardString;

	public RewardLine(String rewardString) {
		this.rewardString = rewardString.trim();
	}

	public RewardLine(RewardLine copy) {
	    this.rewardString = copy.getRewardString();
    }

	public String getRewardString() {
	    return rewardString;
    }

	public boolean isEmpty() {
	    return Strings.isNullOrEmpty(rewardString);
    }
	
	public Map<Tag, List<String>> parse() {
		String parts[] = splitTags();
		Map<Tag, List<String>> settings = new HashMap<>();
		for(String currentLine: parts) {
			if(currentLine == null) {
				continue; 
			}
			
			int firstChar = 0;
			int tagCut = currentLine.indexOf(":");
			int firstSection = currentLine.indexOf("(") + 1;
			int secondSection = currentLine.lastIndexOf(")");
			
			String tagValue = null;
			Tag tag = null;
			String section = null;
			try {
				tagValue = currentLine.substring(firstChar, tagCut).toLowerCase();
				tag = Tag.getTagFromValue(tagValue);
				section = currentLine.substring(firstSection, secondSection);
			} catch(Exception e) {
				Messenger.info(String.format(Messages.ERROR_LINE, currentLine));
			}

			List<String> stringList;
			if((stringList = settings.get(tag)) == null) {
				stringList = new ArrayList<>();
				stringList.add(section);
				settings.put(tag, stringList);
			} else {
				stringList.add(section);
				settings.put(tag, stringList);
			}
		}
		return settings;
	}

	public String[] splitTags() {
		String[] parts = rewardString.split(",");
		List<Integer> brokenParts = new ArrayList<>();
		for (int i = 0; i < parts.length; i++) {
			String current = parts[i];

			if (!Tag.contains(current) && !isCustomTag(current)) {
				brokenParts.add(i);
			}
		}
		
		String[] newParts = new String[parts.length - brokenParts.size()];
		int stringCounter = 0;
		iteration:
		for(int i = 0; i < parts.length; i++) {
			for(int j = 0; j < brokenParts.size(); j++) {
				if(brokenParts.get(j) == i) {
					try {
						newParts[stringCounter - 1] += "," + parts[i];
					} catch(ArrayIndexOutOfBoundsException e) {
						Messenger.info(String.format("%s\"%s\" from \"%s\"", Messages.ERROR_LINE, parts[i].trim(), rewardString.trim()));
					}
					continue iteration;
				}
			}
			
			newParts[stringCounter] = parts[i];
			stringCounter++;
		}
		
		return Messenger.trim(newParts);
	}

	private static final java.util.regex.Pattern CUSTOM_TAG =
			java.util.regex.Pattern.compile("^\\s*([a-zA-Z][a-zA-Z0-9_-]*):\\(");

	/** A part that starts like {@code name:(}: a tag, built in or custom (see {@link RewardTags}). */
	private static boolean isCustomTag(String part) {
		return CUSTOM_TAG.matcher(part).find();
	}

	/**
	 * The tags that aren't built in, by lower-case name, with their values split on commas and trimmed. Custom
	 * tags are kept even when no plugin has registered them (yet).
	 *
	 * @return the custom tags, in the order they appear
	 */
	public Map<String, List<String>> parseCustom() {
		Map<String, List<String>> custom = new java.util.LinkedHashMap<>();
		for (String part : splitTags()) {
			if (part == null) {
				continue;
			}
			java.util.regex.Matcher matcher = CUSTOM_TAG.matcher(part);
			int end = part.lastIndexOf(")");
			if (!matcher.find() || end < matcher.end()) {
				continue;
			}
			String name = matcher.group(1).toLowerCase(java.util.Locale.ROOT);
			if (Tag.getTagFromValue(name) != null) {
				continue;
			}
			List<String> values = custom.computeIfAbsent(name, key -> new ArrayList<>());
			for (String value : part.substring(matcher.end(), end).split(",")) {
				if (!value.trim().isEmpty()) {
					values.add(value.trim());
				}
			}
		}
		return custom;
	}

	@Override
	public String toString() {
		return this.rewardString;
	}
}
