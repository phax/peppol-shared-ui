/*
 * Copyright (C) 2014-2026 Philip Helger (www.helger.com)
 * philip[at]helger[dot]com
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.helger.peppol.sharedui.page;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import com.helger.base.callback.ICallback;
import com.helger.html.hc.IHCNode;
import com.helger.photon.uicore.page.WebPageExecutionContext;

/**
 * Callback to provide an additional node for a web page, e.g. custom content
 * before or after a form.
 *
 * @author Philip Helger
 * @since 0.12.2
 */
@FunctionalInterface
public interface IWebPageNodeCallback extends ICallback
{
  /**
   * Get the node to be added to the page.
   *
   * @param aWPEC
   *        The current web page execution context. Never <code>null</code>.
   * @return The node to be added. May be <code>null</code> to add nothing.
   */
  @Nullable
  IHCNode getNode (@NonNull WebPageExecutionContext aWPEC);
}
