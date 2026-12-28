/*******************************************************************************
 * Copyright (c) 2026 Thomas Raddatz
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Common Public License v1.0
 * which accompanies this distribution, and is available at
 * http://www.eclipse.org/legal/cpl-v10.html
 *******************************************************************************/

package de.tools400.perspectivetransfer;

import org.eclipse.osgi.util.NLS;

public class Messages extends NLS {
    private static final String BUNDLE_NAME = "de.tools400.perspectivetransfer.messages"; //$NON-NLS-1$

    public static String Description_preference_page;

    public static String Label_Group_Export;
    public static String Label_Group_Import;
    public static String Label_To_file_colon;
    public static String Label_From_file_colon;
    public static String Label_Browse_dots;
    public static String Label_Select_all;
    public static String Label_Deselect_all;
    public static String Label_Export;
    public static String Label_Import;
    public static String Label_Import_dots;
    public static String Label_Import_perspectives;
    public static String Label_No_saved_perspectives;
    public static String Label_Preference_files;
    public static String Label_All_files;

    public static String Label_Column_Perspective;
    public static String Label_Column_Action;
    public static String Label_Column_Missing_views;
    public static String Label_Action_New;
    public static String Label_Action_Replace;
    public static String Label_Action_Replace_A;
    public static String Label_Missing_views_colon;

    public static String Title_Import_perspectives;
    public static String Description_Import_perspectives;
    public static String Info_Reading_file;
    public static String Warning_Missing_views;
    public static String Error_No_perspectives_in_file;
    public static String Error_File_not_found;
    public static String Error_Cannot_read_file_A;
    public static String Error_Cannot_import_A;
    public static String Info_Imported_A_perspectives;
    public static String Info_Reset_open_perspectives_A;
    public static String Error_Not_imported_A;

    public static String Title_Export_perspectives;
    public static String Question_Replace_file_A;
    public static String Info_Exported_A_perspectives_to_B;
    public static String Error_Full_path_required;
    public static String Error_Folder_not_found_A;
    public static String Error_Cannot_export_A;
    public static String Error_Not_exported_A;
    public static String Error_Invalid_file_name_A;
    public static String Error_Access_denied_A;
    public static String Error_Cannot_read_perspectives_A;

    static {
        // initialize resource bundle
        NLS.initializeMessages(BUNDLE_NAME, Messages.class);
    }

    private Messages() {
    }
}
